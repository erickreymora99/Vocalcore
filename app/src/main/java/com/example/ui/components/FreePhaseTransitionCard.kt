package com.example.ui.components

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ChoralMethodology
import com.example.model.NoteNotation
import com.example.model.VocalRegister
import com.example.model.VowelIpaPreference
import com.example.ui.theme.LocalVocalCorColors
import com.example.ui.theme.SerifFontFamily

@Composable
fun FreePhaseTransitionCard(
    recommendation: ChoralMethodology.NextExerciseRecommendation,
    isDirectorView: Boolean,
    onContinueAndStart: () -> Unit,
    onPrepareAndExplain: () -> Unit,
    onRestartSequence: () -> Unit,
    onDismiss: () -> Unit,
    notation: NoteNotation = NoteNotation.LATIN,
    allowVowelMod: Boolean = true,
    ipaPreference: VowelIpaPreference = VowelIpaPreference.PURE_ES,
    previewRootMidi: Int = 48,
    previewShift: Int = 0,
    modifier: Modifier = Modifier
) {
    val ext = LocalVocalCorColors.current
    val nextEx = recommendation.targetExercise

    BackHandler(onBack = onDismiss)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("free_phase_transition_card"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, ext.accentAmber)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = ext.inTune,
                        modifier = Modifier.size(20.dp)
                    )
                    Column {
                        Text(
                            text = recommendation.headline,
                            style = MaterialTheme.typography.labelLarge,
                            color = ext.inTune,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (nextEx != null) {
                                "Siguiente · Fase ${nextEx.phase.order} de 9: ${nextEx.name}"
                            } else {
                                "Ciclo completo hasta Enfriamiento"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = SerifFontFamily,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("free_transition_close_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Cerrar recomendación",
                        tint = ext.inkSecondary
                    )
                }
            }

            Text(
                text = recommendation.rationale,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ext.accentAmber.copy(alpha = 0.11f),
                border = BorderStroke(1.dp, ext.accentAmber.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "Recomendación",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = ext.accentAmber
                    )
                    Text(
                        text = recommendation.recommendationTip,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (nextEx != null) {
                HorizontalDivider(color = ext.lineSubtle)

                if (!nextEx.isGuidedOnly) {
                    ExerciseSequenceStrip(
                        exercise = nextEx,
                        rootMidi = previewRootMidi,
                        shift = previewShift,
                        notation = notation,
                        allowVowelMod = allowVowelMod,
                        passaggioZone = null,
                        activeRegister = VocalRegister.CHEST_MID,
                        ipaPreference = ipaPreference,
                        syllableOverride = null,
                        compact = true
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Cómo hacerlo · ${nextEx.scalePatternLabel} (${nextEx.dynamicMarking})",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.accentAmber
                    )
                    Text(
                        text = if (isDirectorView) nextEx.dirHow else nextEx.how,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Qué vigilar",
                        style = MaterialTheme.typography.labelMedium,
                        color = ext.accentAmber
                    )
                    Text(
                        text = if (isDirectorView) nextEx.effectiveDirWatchOut else nextEx.avoid,
                        style = MaterialTheme.typography.bodySmall,
                        color = ext.inkSecondary
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPrepareAndExplain,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("free_transition_prepare_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isDirectorView) "Explicar" else "Preparar",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = onContinueAndStart,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.accentAmber,
                            contentColor = ext.onAccentAmber
                        ),
                        modifier = Modifier
                            .weight(1.35f)
                            .heightIn(min = 48.dp)
                            .testTag("free_transition_start_next_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Continuar y empezar",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                    ) {
                        Text("Cerrar", maxLines = 1)
                    }
                    Button(
                        onClick = onRestartSequence,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ext.accentAmber,
                            contentColor = ext.onAccentAmber
                        ),
                        modifier = Modifier
                            .weight(1.35f)
                            .heightIn(min = 48.dp)
                            .testTag("free_transition_restart_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Replay,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Volver a Fase 1", maxLines = 1)
                    }
                }
            }
        }
    }
}
