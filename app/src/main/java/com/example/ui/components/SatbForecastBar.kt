package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AlertLevel
import com.example.model.ChoralMethodology
import com.example.model.NoteHelper
import com.example.model.VoiceZoneStatus
import com.example.ui.VocalCorUiState
import com.example.ui.theme.LocalVocalCorColors
import com.example.ui.theme.tabular

/**
 * Returns (label, color) for a voice's predictive or current zone badge, or null when steady & comfortable
 * so changes (Entra ->, Sale ->, Puente ->) stand out visually with zero static noise.
 */
@Composable
fun voiceTransitionBadge(
    enabled: Boolean,
    fitsNow: Boolean,
    currentZone: VoiceZoneStatus,
    pred: ChoralMethodology.SatbPredictiveStatus?
): Pair<String, Color>? {
    val ext = LocalVocalCorColors.current
    if (!enabled) return "Off" to ext.inkSecondary.copy(alpha = 0.55f)
    if (pred != null) {
        return when (pred.transition) {
            ChoralMethodology.VoiceTransition.ENTERING_NEXT -> "Entra →" to ext.inTune
            ChoralMethodology.VoiceTransition.LEAVING_NEXT -> "Sale →" to ext.outOfTune
            ChoralMethodology.VoiceTransition.RESTING -> "Descansa" to ext.inkSecondary.copy(alpha = 0.65f)
            ChoralMethodology.VoiceTransition.STAYING -> {
                val curBridge = currentZone == VoiceZoneStatus.LOW_BRIDGE || currentZone == VoiceZoneStatus.HIGH_BRIDGE
                val nextBridge = pred.nextZone == VoiceZoneStatus.LOW_BRIDGE || pred.nextZone == VoiceZoneStatus.HIGH_BRIDGE
                when {
                    !curBridge && nextBridge -> "Puente →" to ext.accentAmber
                    curBridge -> "Puente" to ext.accentAmber
                    else -> null
                }
            }
        }
    }
    if (!fitsNow) return "Descansa" to ext.inkSecondary.copy(alpha = 0.65f)
    if (currentZone == VoiceZoneStatus.LOW_BRIDGE || currentZone == VoiceZoneStatus.HIGH_BRIDGE) {
        return "Puente" to ext.accentAmber
    }
    return null
}

@Composable
fun PinnedSatbHudRow(
    uiState: VocalCorUiState,
    fitsVoice: (Int) -> Boolean,
    zoneOfVoice: (Int) -> VoiceZoneStatus,
    satbDisplayMidi: (Int) -> Int,
    onToggleSatbVoice: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalVocalCorColors.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("studio_pinned_satb_hud"),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        uiState.voices.forEachIndexed { idx, v ->
            val enabled = uiState.satbEnabled.getOrElse(idx) { false }
            val fit = enabled && fitsVoice(idx)
            val zone = if (fit) zoneOfVoice(idx) else VoiceZoneStatus.OUT
            val pred = uiState.satbPredictiveStatuses.getOrNull(idx)
            val badge = voiceTransitionBadge(enabled, fit, zone, pred)
            val vColor = v.color(ext)
            val isBridge = zone == VoiceZoneStatus.LOW_BRIDGE || zone == VoiceZoneStatus.HIGH_BRIDGE
            val noteLabel = if (fit) NoteHelper.noteName(satbDisplayMidi(idx), uiState.noteNotation) else "—"
            val isSolo = uiState.soloVoiceIndex == idx
            val borderColor = when {
                pred?.transition == ChoralMethodology.VoiceTransition.LEAVING_NEXT -> ext.outOfTune.copy(alpha = 0.7f)
                pred?.transition == ChoralMethodology.VoiceTransition.ENTERING_NEXT -> ext.inTune.copy(alpha = 0.7f)
                isSolo -> vColor
                fit -> vColor.copy(alpha = 0.45f)
                else -> ext.lineSubtle
            }
            val a11yDesc = buildString {
                append(v.fullName)
                if (fit) append(", nota $noteLabel") else append(", en descanso")
                badge?.let { append(", ${it.first}") }
            }

            Surface(
                onClick = { onToggleSatbVoice(idx) },
                shape = RoundedCornerShape(10.dp),
                color = if (isSolo) vColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(if (isSolo) 1.5.dp else 1.dp, borderColor),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = a11yDesc }
                    .testTag("studio_pinned_voice_$idx")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (fit) vColor else ext.lineSubtle)
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = v.shortName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (enabled) vColor else ext.inkSecondary.copy(alpha = 0.45f)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = noteLabel,
                            style = MaterialTheme.typography.labelMedium.tabular(),
                            fontWeight = FontWeight.SemiBold,
                            color = when {
                                !fit -> ext.inkSecondary.copy(alpha = 0.45f)
                                isBridge -> ext.accentAmber
                                else -> MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1
                        )
                    }
                    if (badge != null) {
                        Text(
                            text = badge.first,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = badge.second,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PredictiveAlertBanner(
    dirAlertText: String,
    dirAlertLevel: AlertLevel,
    nextForecastText: String,
    nextForecastLevel: AlertLevel,
    modifier: Modifier = Modifier,
    pillTag: String = "director_alert_pill",
    forecastTag: String = "studio_predictive_forecast_pill"
) {
    val ext = LocalVocalCorColors.current
    val hasForecast = nextForecastText.isNotBlank()
    val hasAlert = dirAlertText.isNotBlank()
    if (!hasForecast && !hasAlert) return

    val alertColor by animateColorAsState(
        targetValue = when (dirAlertLevel) {
            AlertLevel.WARN -> ext.accentAmber
            AlertLevel.STOP -> ext.outOfTune
            AlertLevel.ENTER -> ext.inTune
            AlertLevel.INFO -> ext.inkSecondary
        },
        animationSpec = tween(200),
        label = "alertBannerColor"
    )
    val forecastColor by animateColorAsState(
        targetValue = when (nextForecastLevel) {
            AlertLevel.WARN -> ext.accentAmber
            AlertLevel.STOP -> ext.outOfTune
            AlertLevel.ENTER -> ext.inTune
            AlertLevel.INFO -> MaterialTheme.colorScheme.onSurface
        },
        animationSpec = tween(200),
        label = "forecastBannerColor"
    )
    val borderColor = when {
        hasForecast && (nextForecastLevel == AlertLevel.STOP || nextForecastLevel == AlertLevel.WARN || nextForecastLevel == AlertLevel.ENTER) ->
            forecastColor.copy(alpha = 0.5f)
        hasAlert && (dirAlertLevel == AlertLevel.STOP || dirAlertLevel == AlertLevel.WARN) ->
            alertColor.copy(alpha = 0.45f)
        else -> ext.lineSubtle
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = ext.surfaceHigh,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .testTag(pillTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (hasForecast) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag(forecastTag)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = forecastColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = nextForecastText,
                        style = MaterialTheme.typography.labelLarge.tabular(),
                        fontWeight = FontWeight.SemiBold,
                        color = forecastColor,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (hasAlert) {
                Text(
                    text = dirAlertText,
                    style = MaterialTheme.typography.bodySmall,
                    color = alertColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
