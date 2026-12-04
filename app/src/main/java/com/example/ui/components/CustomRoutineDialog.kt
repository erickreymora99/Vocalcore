package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.model.ChoralCatalog
import com.example.model.RoutineStep
import com.example.model.SweepDirection
import com.example.model.VocalExercise
import com.example.model.VocalRoutine
import com.example.ui.theme.LocalVocalCorColors

@Composable
fun CustomRoutineDialog(
    availableExercises: List<VocalExercise> = ChoralCatalog.exercises,
    onSave: (name: String, description: String, steps: List<RoutineStep>) -> Unit,
    onDismiss: () -> Unit
) {
    val exerciseChoices = availableExercises.ifEmpty { ChoralCatalog.exercises }
    val ext = LocalVocalCorColors.current
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    val steps = remember {
        mutableStateListOf(
            RoutineStep(
                exerciseIndex = 0,
                bpm = 90,
                steps = 6,
                mode = SweepDirection.UP_DOWN,
                label = ChoralCatalog.exercises.first().name
            )
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 18.dp)
                .testTag("custom_routine_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Crear rutina personalizada",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Combina hasta 12 fases con tus ejercicios o patrones propios, tempo y dirección.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 42) name = it },
                    label = { Text("Nombre de la rutina") },
                    placeholder = { Text("Ej. Calentamiento antes de misa") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_routine_name_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { if (it.length <= 120) description = it },
                    label = { Text("Descripción (opcional)") },
                    placeholder = { Text("Notas breves para recordar el enfoque") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_routine_desc_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "FASES (${steps.size}/12)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (steps.size < 12) {
                        OutlinedButton(
                            onClick = {
                                val nextIdx = (steps.size * 2) % exerciseChoices.size
                                val nextEx = exerciseChoices[nextIdx]
                                steps.add(
                                    RoutineStep(
                                        exerciseIndex = nextIdx,
                                        bpm = nextEx.defaultBpm.coerceIn(56, 152),
                                        steps = 6,
                                        mode = SweepDirection.UP_DOWN,
                                        label = nextEx.name,
                                        durationSecOverride = if (nextEx.isGuidedOnly) nextEx.defaultGuidedSeconds else null,
                                        customExerciseId = nextEx.id.takeIf { it.startsWith("custom_pat_") }
                                    )
                                )
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("custom_routine_add_step"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Añadir fase")
                        }
                    }
                }

                steps.forEachIndexed { idx, step ->
                    var exMenuOpen by remember { mutableStateOf(false) }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
                        border = BorderStroke(1.dp, ext.outlineSubtle),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_routine_step_$idx")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Fase ${idx + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                if (steps.size > 1) {
                                    IconButton(
                                        onClick = { steps.removeAt(idx) },
                                        modifier = Modifier.testTag("custom_routine_remove_step_$idx")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Eliminar fase ${idx + 1}",
                                            tint = ext.stop
                                        )
                                    }
                                }
                            }

                            val selectedEx = step.customExerciseId?.let { id ->
                                exerciseChoices.firstOrNull { it.id == id }
                            } ?: exerciseChoices.getOrElse(step.exerciseIndex) { ChoralCatalog.exercises.first() }

                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = { exMenuOpen = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("custom_routine_step_exercise_$idx"),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = selectedEx.name,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(Icons.Filled.ExpandMore, contentDescription = "Cambiar ejercicio")
                                }
                                DropdownMenu(
                                    expanded = exMenuOpen,
                                    onDismissRequest = { exMenuOpen = false }
                                ) {
                                    exerciseChoices.forEachIndexed { choiceIdx, ex ->
                                        val isCustom = ex.id.startsWith("custom_pat_")
                                        DropdownMenuItem(
                                            text = { Text(if (isCustom) "★ ${ex.name}" else ex.name) },
                                            onClick = {
                                                steps[idx] = step.copy(
                                                    exerciseIndex = if (isCustom) choiceIdx else ex.index,
                                                    label = ex.name,
                                                    bpm = ex.defaultBpm.coerceIn(56, 152),
                                                    durationSecOverride = if (ex.isGuidedOnly) ex.defaultGuidedSeconds else null,
                                                    customExerciseId = ex.id.takeIf { isCustom }
                                                )
                                                exMenuOpen = false
                                            }
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StepNumericControl(
                                    label = if (selectedEx.isGuidedOnly) "Pulso" else "BPM",
                                    valueText = "${step.bpm}",
                                    onMinus = {
                                        steps[idx] = step.copy(bpm = (step.bpm - 4).coerceAtLeast(56))
                                    },
                                    onPlus = {
                                        steps[idx] = step.copy(bpm = (step.bpm + 4).coerceAtMost(152))
                                    },
                                    tagPrefix = "custom_step_bpm_$idx"
                                )
                                if (selectedEx.isGuidedOnly) {
                                    val durSec = (step.durationSecOverride ?: selectedEx.defaultGuidedSeconds).coerceIn(15, 120)
                                    StepNumericControl(
                                        label = "Durac.",
                                        valueText = "${durSec}s",
                                        onMinus = {
                                            steps[idx] = step.copy(durationSecOverride = (durSec - 5).coerceAtLeast(15))
                                        },
                                        onPlus = {
                                            steps[idx] = step.copy(durationSecOverride = (durSec + 5).coerceAtMost(120))
                                        },
                                        tagPrefix = "custom_step_count_$idx"
                                    )
                                } else {
                                    StepNumericControl(
                                        label = "Modul.",
                                        valueText = "${step.steps}",
                                        onMinus = {
                                            steps[idx] = step.copy(steps = (step.steps - 1).coerceAtLeast(2))
                                        },
                                        onPlus = {
                                            steps[idx] = step.copy(steps = (step.steps + 1).coerceAtMost(16))
                                        },
                                        tagPrefix = "custom_step_count_$idx"
                                    )
                                }
                            }

                            if (selectedEx.isGuidedOnly) {
                                Text(
                                    text = "Fase guiada por tiempo y respiración (sin transposición)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ext.inkSecondary
                                )
                            } else {
                                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                    SweepDirection.entries.forEachIndexed { dIdx, dir ->
                                        SegmentedButton(
                                            selected = step.mode == dir,
                                            onClick = { steps[idx] = step.copy(mode = dir) },
                                            shape = SegmentedButtonDefaults.itemShape(dIdx, SweepDirection.entries.size)
                                        ) {
                                            Text(dir.label, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("custom_routine_cancel_button")
                    ) {
                        Text("Cancelar")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(name, description, steps.toList()) },
                        enabled = name.isNotBlank() && steps.isNotEmpty(),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("custom_routine_save_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Guardar rutina")
                    }
                }
            }
        }
    }
}

@Composable
fun ImportRoutineDialog(
    onImport: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    var codeText by remember { mutableStateOf("") }
    var invalidError by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("import_routine_dialog")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Importar rutina coral",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Pega el código compartido por tu director (empieza por VOCALCOR1:).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = codeText,
                    onValueChange = {
                        codeText = it
                        invalidError = false
                    },
                    label = { Text("Código de rutina") },
                    placeholder = { Text("VOCALCOR1:...") },
                    isError = invalidError,
                    supportingText = if (invalidError) {
                        { Text("Revisa que el código esté completo.") }
                    } else null,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("import_routine_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (!onImport(codeText)) {
                                invalidError = true
                            }
                        },
                        enabled = codeText.isNotBlank(),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("import_routine_confirm_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Importar")
                    }
                }
            }
        }
    }
}

@Composable
fun ShareRoutineDialog(
    routine: VocalRoutine,
    shareCode: String,
    onCopyCode: () -> Unit,
    onShareExternal: () -> Unit,
    onDismiss: () -> Unit
) {
    val ext = LocalVocalCorColors.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("share_routine_dialog")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Compartir «${routine.name}»",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Envía este código al grupo de WhatsApp o Telegram del coro para que importen la secuencia exacta.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, ext.outlineSubtle)
                ) {
                    Text(
                        text = shareCode,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onCopyCode,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("share_routine_copy_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copiar")
                    }
                    Button(
                        onClick = onShareExternal,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("share_routine_send_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Enviar")
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) {
                        Text("Cerrar")
                    }
                }
            }
        }
    }
}

@Composable
private fun StepNumericControl(
    label: String,
    valueText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    tagPrefix: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        IconButton(
            onClick = onMinus,
            modifier = Modifier.size(48.dp).testTag("${tagPrefix}_minus")
        ) {
            Icon(Icons.Filled.Remove, contentDescription = "Reducir $label", modifier = Modifier.size(18.dp))
        }
        Text(
            text = valueText,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
        IconButton(
            onClick = onPlus,
            modifier = Modifier.size(48.dp).testTag("${tagPrefix}_plus")
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Aumentar $label", modifier = Modifier.size(18.dp))
        }
    }
}
