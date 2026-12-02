package com.example.model

import kotlin.math.roundToInt

data class BreathStepSample(
    val phase: BreathPhase,
    val beatInPhase: Int,
    val totalBeatsInPhase: Int,
    val phaseProgress: Float,
    val beatDotsActive: Int,
    val beatDotsTotal: Int,
    val syllable: String
)

/**
 * Pure choral pedagogy, voice-fitting, SATB voicing, breath-cycle, and coach cursor calculations
 * shared directly between ViewModel playback logic and JVM methodology verification tests.
 */
object ChoralMethodology {

    fun fitsVoicePart(
        voice: VoicePart,
        rootMidi: Int,
        exercise: VocalExercise,
        bridgeEnabled: Boolean
    ): Boolean {
        if (exercise.isGuidedOnly) return true
        val lo = voice.effectiveLo(bridgeEnabled)
        val hi = voice.effectiveHi(bridgeEnabled)
        return rootMidi + voice.shift + exercise.minOffset >= lo &&
            rootMidi + voice.shift + exercise.maxOffset <= hi
    }

    fun zoneOfVoicePart(
        voice: VoicePart,
        rootMidi: Int,
        exercise: VocalExercise,
        bridgeEnabled: Boolean
    ): VoiceZoneStatus {
        if (exercise.isGuidedOnly) return VoiceZoneStatus.OK
        if (!fitsVoicePart(voice, rootMidi, exercise, bridgeEnabled)) return VoiceZoneStatus.OUT
        if (rootMidi + voice.shift + exercise.minOffset < voice.loComfort) return VoiceZoneStatus.LOW_BRIDGE
        if (rootMidi + voice.shift + exercise.maxOffset > voice.hiComfort) return VoiceZoneStatus.HIGH_BRIDGE
        return VoiceZoneStatus.OK
    }

    fun anyVoiceFits(
        rootMidi: Int,
        voices: List<VoicePart>,
        satbEnabled: List<Boolean>,
        isDirectorView: Boolean,
        role: UserRole,
        guideMode: GuideVoiceMode,
        exercise: VocalExercise,
        bridgeEnabled: Boolean
    ): Boolean {
        return when {
            isDirectorView -> voices.indices.any { i ->
                satbEnabled.getOrElse(i) { false } &&
                    fitsVoicePart(voices[i], rootMidi, exercise, bridgeEnabled)
            }
            role == UserRole.SOLO -> {
                if (guideMode == GuideVoiceMode.WOMEN) {
                    fitsVoicePart(voices[2], rootMidi, exercise, bridgeEnabled) ||
                        fitsVoicePart(voices[3], rootMidi, exercise, bridgeEnabled)
                } else {
                    fitsVoicePart(voices[0], rootMidi, exercise, bridgeEnabled) ||
                        fitsVoicePart(voices[1], rootMidi, exercise, bridgeEnabled)
                }
            }
            else -> {
                val vi = role.voiceIndex ?: 1
                fitsVoicePart(voices[vi], rootMidi, exercise, bridgeEnabled)
            }
        }
    }

    fun comfortRootFor(
        voices: List<VoicePart>,
        satbEnabled: List<Boolean>,
        isDirectorView: Boolean,
        role: UserRole,
        guideMode: GuideVoiceMode,
        exercise: VocalExercise,
        sweepDirection: SweepDirection,
        bridgeEnabled: Boolean
    ): Int {
        val pct = when {
            sweepDirection == SweepDirection.DOWN -> 0.68f
            exercise.maxOffset - exercise.minOffset >= 10 || exercise.isExtensionPhase -> 0.26f
            else -> 0.34f
        }
        if (isDirectorView) {
            val activeVoices = voices.indices.filter { satbEnabled.getOrElse(it) { false } }.map { voices[it] }
            if (activeVoices.isNotEmpty()) {
                val allFitRoots = (NoteHelper.MIN_MIDI..NoteHelper.MAX_MIDI).filter { root ->
                    activeVoices.all { v -> fitsVoicePart(v, root, exercise, bridgeEnabled) }
                }
                if (allFitRoots.isNotEmpty()) {
                    val loR = allFitRoots.first()
                    val hiR = allFitRoots.last()
                    return (loR + ((hiR - loR) * pct).roundToInt()).coerceIn(NoteHelper.MIN_MIDI, NoteHelper.MAX_MIDI)
                }
                val minOverlap = if (activeVoices.size >= 3) 2 else 1
                val majorityFit = (NoteHelper.MIN_MIDI..NoteHelper.MAX_MIDI).filter { root ->
                    activeVoices.count { v -> fitsVoicePart(v, root, exercise, bridgeEnabled) } >= minOverlap
                }
                if (majorityFit.isNotEmpty()) {
                    val loR = majorityFit.first()
                    val hiR = majorityFit.last()
                    return (loR + ((hiR - loR) * pct).roundToInt()).coerceIn(NoteHelper.MIN_MIDI, NoteHelper.MAX_MIDI)
                }
            }
            val firstIdx = satbEnabled.indexOfFirst { it }.coerceAtLeast(0)
            val v = voices[firstIdx]
            val loR = v.loComfort - v.shift - exercise.minOffset
            val hiR = v.hiComfort - v.shift - exercise.maxOffset
            return if (loR > hiR) {
                (v.effectiveLo(bridgeEnabled) - v.shift - exercise.minOffset).coerceIn(NoteHelper.MIN_MIDI, NoteHelper.MAX_MIDI)
            } else {
                (loR + ((hiR - loR) * pct).roundToInt()).coerceIn(NoteHelper.MIN_MIDI, NoteHelper.MAX_MIDI)
            }
        }
        val v = when (role) {
            UserRole.SOLO -> if (guideMode == GuideVoiceMode.WOMEN) voices[2] else voices[1]
            else -> voices[role.voiceIndex ?: 1]
        }
        val loR = v.loComfort - v.shift - exercise.minOffset
        val hiR = v.hiComfort - v.shift - exercise.maxOffset
        return if (loR > hiR) {
            (v.effectiveLo(bridgeEnabled) - v.shift - exercise.minOffset).coerceIn(NoteHelper.MIN_MIDI, NoteHelper.MAX_MIDI)
        } else {
            (loR + ((hiR - loR) * pct).roundToInt()).coerceIn(NoteHelper.MIN_MIDI, NoteHelper.MAX_MIDI)
        }
    }

    fun satbChordNotes(
        voices: List<VoicePart>,
        satbEnabled: List<Boolean>,
        rootMidi: Int,
        bridgeEnabled: Boolean,
        minorThird: Boolean = false
    ): List<Int> {
        val intervals = if (minorThird) intArrayOf(0, 7, 12, 15) else intArrayOf(0, 7, 12, 16)
        var prev: Int? = null
        return voices.indices.mapNotNull { idx ->
            if (!satbEnabled.getOrElse(idx) { false }) return@mapNotNull null
            val v = voices[idx]
            var note = rootMidi + intervals[idx]
            val lo = v.effectiveLo(bridgeEnabled)
            val hi = v.effectiveHi(bridgeEnabled)
            while (note < lo && note + 12 <= hi) note += 12
            while (note > hi && note - 12 >= lo) note -= 12
            if (prev != null) {
                while (note < prev!! && note + 12 <= hi) note += 12
            }
            val clamped = note.coerceIn(NoteHelper.MIN_MIDI, NoteHelper.MAX_MIDI)
            prev = clamped
            clamped
        }
    }

    fun computeBreathStep(
        elapsedBeatsRaw: Float,
        inhaleBeats: Int,
        holdBeats: Int,
        exhaleBeats: Int,
        restBeats: Int
    ): BreathStepSample {
        val inh = inhaleBeats.coerceIn(2, 8)
        val hld = holdBeats.coerceIn(0, 8)
        val exh = exhaleBeats.coerceIn(4, 16)
        val rst = restBeats.coerceIn(1, 4)
        val cycleBeats = inh + hld + exh + rst
        val elapsedBeats = elapsedBeatsRaw.coerceIn(0f, cycleBeats.toFloat() - 0.001f)
        val b = elapsedBeats.toInt().coerceIn(0, cycleBeats - 1)
        val phase: BreathPhase = when {
            b < inh -> BreathPhase.INHALE
            hld > 0 && b < inh + hld -> BreathPhase.HOLD
            b < inh + hld + exh -> BreathPhase.EXHALE
            else -> BreathPhase.REST
        }
        val bIn: Int = when (phase) {
            BreathPhase.INHALE -> b + 1
            BreathPhase.HOLD -> b - inh + 1
            BreathPhase.EXHALE -> b - inh - hld + 1
            BreathPhase.REST, BreathPhase.IDLE -> b - inh - hld - exh + 1
        }
        val bTot: Int = when (phase) {
            BreathPhase.INHALE -> inh
            BreathPhase.HOLD -> hld.coerceAtLeast(1)
            BreathPhase.EXHALE -> exh
            BreathPhase.REST, BreathPhase.IDLE -> rst
        }
        val prog: Float = when (phase) {
            BreathPhase.INHALE -> (elapsedBeats / inh.toFloat()).coerceIn(0f, 1f)
            BreathPhase.HOLD -> ((elapsedBeats - inh) / hld.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            BreathPhase.EXHALE -> ((elapsedBeats - inh - hld) / exh.toFloat()).coerceIn(0f, 1f)
            BreathPhase.REST, BreathPhase.IDLE -> ((elapsedBeats - inh - hld - exh) / rst.toFloat()).coerceIn(0f, 1f)
        }
        val syl = when (phase) {
            BreathPhase.INHALE -> "INHALA"
            BreathPhase.HOLD -> "CONTÉN"
            BreathPhase.EXHALE -> if (bIn == bTot) "/ʃ/" else "/s/"
            BreathPhase.REST -> "SUELTA"
            BreathPhase.IDLE -> ""
        }
        return BreathStepSample(
            phase = phase,
            beatInPhase = bIn,
            totalBeatsInPhase = bTot,
            phaseProgress = prog,
            beatDotsActive = (bIn - 1).coerceIn(0, bTot - 1),
            beatDotsTotal = bTot.coerceIn(1, 16),
            syllable = syl
        )
    }

    fun coachCursorBeat(
        nowMs: Long,
        t0Ms: Long,
        tSingMs: Long,
        patternBeats: Float,
        beatDurationMs: Float,
        isCallAndResponse: Boolean
    ): Float {
        if (beatDurationMs <= 1f) return -1f
        return when {
            isCallAndResponse && nowMs >= tSingMs -> (nowMs - tSingMs) / beatDurationMs
            isCallAndResponse && nowMs >= t0Ms + (patternBeats * beatDurationMs).toLong() -> -1f
            nowMs >= t0Ms -> (nowMs - t0Ms) / beatDurationMs
            else -> -1f
        }
    }
}
