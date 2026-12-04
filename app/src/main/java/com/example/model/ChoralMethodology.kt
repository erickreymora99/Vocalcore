package com.example.model

import kotlin.math.log2
import kotlin.math.pow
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
        val isCooldown = exercise.phase == WarmupPhase.COOLDOWN
        val effectiveBridge = if (isCooldown) false else bridgeEnabled
        val pct = when {
            isCooldown -> 0.25f
            sweepDirection == SweepDirection.DOWN -> 0.68f
            exercise.maxOffset - exercise.minOffset >= 10 || exercise.isExtensionPhase -> 0.26f
            else -> 0.34f
        }
        if (isDirectorView) {
            val activeVoices = voices.indices.filter { satbEnabled.getOrElse(it) { false } }.map { voices[it] }
            if (activeVoices.isNotEmpty()) {
                val allFitRoots = (NoteHelper.MIN_MIDI..NoteHelper.MAX_MIDI).filter { root ->
                    activeVoices.all { v -> fitsVoicePart(v, root, exercise, effectiveBridge) }
                }
                if (allFitRoots.isNotEmpty()) {
                    val loR = allFitRoots.first()
                    val hiR = allFitRoots.last()
                    return (loR + ((hiR - loR) * pct).roundToInt()).coerceIn(NoteHelper.MIN_MIDI, NoteHelper.MAX_MIDI)
                }
                val minOverlap = if (activeVoices.size >= 3) 2 else 1
                val majorityFit = (NoteHelper.MIN_MIDI..NoteHelper.MAX_MIDI).filter { root ->
                    activeVoices.count { v -> fitsVoicePart(v, root, exercise, effectiveBridge) } >= minOverlap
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
                (v.effectiveLo(effectiveBridge) - v.shift - exercise.minOffset).coerceIn(NoteHelper.MIN_MIDI, NoteHelper.MAX_MIDI)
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
            (v.effectiveLo(effectiveBridge) - v.shift - exercise.minOffset).coerceIn(NoteHelper.MIN_MIDI, NoteHelper.MAX_MIDI)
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
        return voiceChordWithIntervals(voices, satbEnabled, rootMidi, bridgeEnabled, intervals)
    }

    /**
     * Harmonic SATB accompaniment per melody scale degree that eliminates semitone (♭2) clashes:
     * - 1, 3, 5, 8 -> I Major (0, 7, 12, 16)
     * - ♭3         -> i minor (0, 7, 12, 15)
     * - 4          -> IV subdominant (0, 5, 9, 12 -> C, F, A, C)
     * - 2, 7       -> V7 dominant over 5th (-5, 2, 5, 11 -> G, D, F, B), or compact upper voicing (7, 11, 14, 17) when Bass would wrap up
     * - 6          -> IV subdominant (0, 5, 9, 12 -> C, F, A, C)
     * - Other      -> Open fifth (0, 7, 12, 19)
     */
    fun smartSatbChordNotes(
        voices: List<VoicePart>,
        satbEnabled: List<Boolean>,
        rootMidi: Int,
        bridgeEnabled: Boolean,
        melodyOffsetSemitones: Int
    ): List<Int> {
        val pc = ((melodyOffsetSemitones % 12) + 12) % 12
        val bassLo = voices.firstOrNull()?.effectiveLo(bridgeEnabled) ?: 43
        val intervals = when (pc) {
            0, 4, 7 -> intArrayOf(0, 7, 12, 16)
            3 -> intArrayOf(0, 7, 12, 15)
            5, 9 -> intArrayOf(0, 5, 9, 12)
            2, 11 -> if (rootMidi - 5 < bassLo) intArrayOf(7, 11, 14, 17) else intArrayOf(-5, 2, 5, 11)
            else -> intArrayOf(0, 7, 12, 19)
        }
        return voiceChordWithIntervals(voices, satbEnabled, rootMidi, bridgeEnabled, intervals)
    }

    private fun voiceChordWithIntervals(
        voices: List<VoicePart>,
        satbEnabled: List<Boolean>,
        rootMidi: Int,
        bridgeEnabled: Boolean,
        intervals: IntArray
    ): List<Int> {
        var prev: Int? = null
        return voices.indices.mapNotNull { idx ->
            if (!satbEnabled.getOrElse(idx) { false }) return@mapNotNull null
            val v = voices[idx]
            var note = rootMidi + intervals[idx]
            val lo = v.effectiveLo(bridgeEnabled)
            val hi = v.effectiveHi(bridgeEnabled)
            while (note < lo && note + 12 <= hi) note += 12
            while (note > hi && note - 12 >= lo) note -= 12
            val prevNote = prev
            if (prevNote != null) {
                while (note < prevNote && note + 12 <= hi) note += 12
            }
            val clamped = note.coerceIn(NoteHelper.MIN_MIDI, NoteHelper.MAX_MIDI)
            prev = clamped
            clamped
        }
    }

    fun classifyRegister(
        maxSungMidi: Int,
        minSungMidi: Int,
        voice: VoicePart,
        passaggio: PassaggioZone
    ): VocalRegister {
        val p1 = passaggio.firstPassaggioMidi
        val p2 = passaggio.secondPassaggioMidi
        return when {
            maxSungMidi > voice.hiComfort || minSungMidi < voice.loComfort -> VocalRegister.OUT_OF_RANGE
            maxSungMidi >= p2 -> VocalRegister.HEAD
            maxSungMidi >= p1 -> VocalRegister.PASSAGGIO
            maxSungMidi >= p1 - 3 -> VocalRegister.MIXED
            maxSungMidi >= voice.loComfort + 5 -> VocalRegister.CHEST_MID
            else -> VocalRegister.CHEST_LOW
        }
    }

    fun isAbovePassaggio(
        maxSungMidi: Int,
        voice: VoicePart,
        passaggio: PassaggioZone
    ): Boolean {
        return maxSungMidi >= maxOf(passaggio.firstPassaggioMidi, voice.loComfort + 8)
    }

    fun stepEstimatedSeconds(
        step: RoutineStep,
        exercises: List<VocalExercise>,
        sovtDurationSec: Int = 75,
        customExercises: List<VocalExercise> = emptyList()
    ): Double {
        val ex = step.customExerciseId?.let { id -> customExercises.firstOrNull { it.id == id } }
            ?: exercises.getOrElse(step.exerciseIndex) { exercises.first() }
        if (ex.isGuidedOnly) {
            return (step.durationSecOverride ?: ex.defaultGuidedSeconds).toDouble()
        }
        val effectiveReps = effectiveRepsForStep(step, ex, sovtDurationSec)
        val beatSec = 60.0 / step.bpm.coerceIn(56, 152)
        val totalBeats = 4.0 +
            effectiveReps * (ex.totalBeats + ex.tailBeats).toDouble() +
            (effectiveReps - 1).coerceAtLeast(0) * 2.0
        val rawSec = totalBeats * beatSec
        val cap = step.durationSecOverride?.toDouble()
            ?: if (ex.usesSovtTimer) sovtDurationSec.coerceIn(30, 180).toDouble() else null
        return if (cap != null) kotlin.math.min(rawSec, cap) else rawSec
    }

    fun effectiveRepsForStep(
        step: RoutineStep,
        exercise: VocalExercise,
        sovtDurationSec: Int = 75
    ): Int {
        if (exercise.isGuidedOnly) return 1
        val baseReps = step.steps.coerceIn(1, 16)
        val targetSec = step.durationSecOverride
            ?: if (exercise.usesSovtTimer) sovtDurationSec.coerceIn(30, 180) else return baseReps
        val beatSec = 60.0 / step.bpm.coerceIn(56, 152)
        val cycleBeats = (exercise.totalBeats + exercise.tailBeats + 2f).toDouble().coerceAtLeast(4.0)
        val fit = ((targetSec / beatSec - 2.0) / cycleBeats).roundToInt().coerceIn(2, 16)
        return kotlin.math.min(baseReps, fit.coerceAtLeast(2)).coerceAtLeast(1)
    }

    /**
     * Returns the expected melodic semitone offset at [beat] along [exercise], interpolating
     * smoothly across continuous-glide (siren) events to match audio synth and pitch coach.
     */
    fun expectedOffsetAtBeat(exercise: VocalExercise, beat: Float): Float {
        if (exercise.events.isEmpty()) return 0f
        var acc = 0f
        var prevNote = exercise.events.first().notes.firstOrNull()?.toFloat() ?: 0f
        for ((idx, ev) in exercise.events.withIndex()) {
            val end = acc + ev.beats
            val target = ev.notes.firstOrNull()?.toFloat() ?: prevNote
            if (beat < end || idx == exercise.events.lastIndex) {
                return if (ev.isContinuousGlide && idx > 0 && ev.beats > 0f) {
                    val t = ((beat - acc) / ev.beats).coerceIn(0f, 1f)
                    val smooth = t * t * (3f - 2f * t)
                    prevNote + (target - prevNote) * smooth
                } else {
                    target
                }
            }
            prevNote = target
            acc = end
        }
        return prevNote
    }

    fun generateTimeBoxedRoutine(
        targetMinutes: Int,
        exercises: List<VocalExercise> = ChoralCatalog.exercises
    ): VocalRoutine {
        val mins = targetMinutes.coerceIn(4, 20)
        val targetSec = mins * 60.0
        val templateSteps = when {
            mins <= 6 -> listOf(
                RoutineStep(0, 72, 1, SweepDirection.UP_DOWN, "Alineación corporal", durationSecOverride = 25),
                RoutineStep(1, 72, 1, SweepDirection.UP_DOWN, "Respiración", durationSecOverride = 30),
                RoutineStep(14, 86, 8, SweepDirection.UP_DOWN, "Sirena SOVT continua"),
                RoutineStep(5, 90, 9, SweepDirection.UP_DOWN, "Resonancia frontal"),
                RoutineStep(11, 80, 7, SweepDirection.UP_DOWN, "Unificación vocal")
            )
            mins <= 10 -> listOf(
                RoutineStep(0, 72, 1, SweepDirection.UP_DOWN, "Alineación corporal", durationSecOverride = 30),
                RoutineStep(1, 72, 1, SweepDirection.UP_DOWN, "Respiración", durationSecOverride = 40),
                RoutineStep(14, 86, 9, SweepDirection.UP_DOWN, "Sirena SOVT continua"),
                RoutineStep(4, 84, 6, SweepDirection.UP_DOWN, "Inicio coordinado"),
                RoutineStep(16, 88, 9, SweepDirection.DOWN, "Descenso de mezcla"),
                RoutineStep(17, 90, 9, SweepDirection.UP_DOWN, "Extensión de 6ª"),
                RoutineStep(11, 80, 7, SweepDirection.UP_DOWN, "Unificación vocal"),
                RoutineStep(13, 76, 5, SweepDirection.DOWN, "Enfriamiento")
            )
            else -> listOf(
                RoutineStep(0, 72, 1, SweepDirection.UP_DOWN, "Alineación corporal", durationSecOverride = 35),
                RoutineStep(1, 72, 1, SweepDirection.UP_DOWN, "Respiración", durationSecOverride = 45),
                RoutineStep(14, 84, 11, SweepDirection.UP_DOWN, "Sirena SOVT continua"),
                RoutineStep(4, 82, 7, SweepDirection.UP_DOWN, "Inicio coordinado"),
                RoutineStep(5, 88, 11, SweepDirection.UP_DOWN, "Resonancia frontal"),
                RoutineStep(16, 86, 9, SweepDirection.DOWN, "Descenso de mezcla"),
                RoutineStep(7, 90, 11, SweepDirection.UP_DOWN, "Extensión en octava"),
                RoutineStep(18, 104, 11, SweepDirection.UP_DOWN, "Dicción ágil"),
                RoutineStep(12, 80, 7, SweepDirection.UP_DOWN, "Empaste armónico"),
                RoutineStep(13, 74, 6, SweepDirection.DOWN, "Enfriamiento")
            )
        }
        val baseTotal = templateSteps.sumOf { stepEstimatedSeconds(it, exercises) }.coerceAtLeast(60.0)
        val ratio = (targetSec / baseTotal).coerceIn(0.65, 1.55)
        val scaledSteps = templateSteps.map { st ->
            val ex = exercises.getOrElse(st.exerciseIndex) { exercises.first() }
            if (ex.isGuidedOnly) {
                val scaledSec = ((st.durationSecOverride ?: ex.defaultGuidedSeconds) * ratio)
                    .roundToInt().coerceIn(20, 75)
                st.copy(durationSecOverride = scaledSec)
            } else {
                val scaledReps = (st.steps * ratio).roundToInt().coerceIn(4, 14)
                st.copy(steps = scaledReps)
            }
        }
        val finalMins = (scaledSteps.sumOf { stepEstimatedSeconds(it, exercises) } / 60.0)
            .roundToInt().coerceAtLeast(1)
        return VocalRoutine(
            id = "gen_${mins}m",
            name = "Rutina generada · $mins min",
            accentColor = androidx.compose.ui.graphics.Color(0xFF0F766E),
            description = "Secuencia coral balanceada automáticamente para completar todas las fases en ~$finalMins min reales.",
            tags = listOf("${scaledSteps.size} fases", "~$finalMins min", "Generada"),
            steps = scaledSteps
        )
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
        val exh = exhaleBeats.coerceIn(4, 24)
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
            beatDotsTotal = bTot.coerceIn(1, 24),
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

    fun nextSweepRootPreview(
        rootMidi: Int,
        currentDirection: Int,
        stepSemitones: Int,
        sweepDirection: SweepDirection,
        bridgeEnabled: Boolean,
        voices: List<VoicePart>,
        satbEnabled: List<Boolean>,
        isDirectorView: Boolean,
        role: UserRole,
        guideMode: GuideVoiceMode,
        exercise: VocalExercise,
        lockPitch: Boolean
    ): Pair<Int, Int>? {
        if (exercise.isGuidedOnly || lockPitch) return null
        val dir = if (currentDirection < 0) -1 else 1
        val step = stepSemitones.coerceIn(1, 2)
        val candidate = rootMidi + dir * step
        val fitsForward = anyVoiceFits(
            rootMidi = candidate,
            voices = voices,
            satbEnabled = satbEnabled,
            isDirectorView = isDirectorView,
            role = role,
            guideMode = guideMode,
            exercise = exercise,
            bridgeEnabled = bridgeEnabled
        )
        if (fitsForward) return candidate to dir
        if (dir > 0 && sweepDirection == SweepDirection.UP_DOWN) {
            val downCandidate = rootMidi - step
            val fitsDown = anyVoiceFits(
                rootMidi = downCandidate,
                voices = voices,
                satbEnabled = satbEnabled,
                isDirectorView = isDirectorView,
                role = role,
                guideMode = guideMode,
                exercise = exercise,
                bridgeEnabled = bridgeEnabled
            )
            if (fitsDown) return downCandidate to -1
        }
        return null
    }

    fun justFifthFrequencyHz(rootMidi: Int, a4Hz: Int = 440): Double {
        val rootHz = a4Hz * 2.0.pow((rootMidi - 69) / 12.0)
        return rootHz * 1.5
    }

    fun justThirdFrequencyHz(rootMidi: Int, a4Hz: Int = 440, minor: Boolean = false): Double {
        val rootHz = a4Hz * 2.0.pow((rootMidi - 69) / 12.0)
        return rootHz * if (minor) (6.0 / 5.0) else (5.0 / 4.0)
    }

    fun centsFromTargetHz(detectedHz: Float, targetHz: Double): Float {
        if (detectedHz <= 0f || targetHz <= 0.0) return 0f
        val rawCents = 1200.0 * log2(detectedHz.toDouble() / targetHz)
        val octaves = (rawCents / 1200.0).roundToInt()
        return (rawCents - octaves * 1200.0).toFloat()
    }

    fun estimateBluetoothLatencyFromPeaks(
        pingSentMs: List<Long>,
        detectedPeakMs: List<Long>,
        hardwareMicLagMs: Long = 68L
    ): Int? {
        if (pingSentMs.isEmpty() || detectedPeakMs.isEmpty()) return null
        val delays = mutableListOf<Long>()
        for (sent in pingSentMs) {
            val hit = detectedPeakMs.firstOrNull { peak ->
                val delta = peak - sent
                delta in 40L..600L
            }
            if (hit != null) {
                delays.add((hit - sent - hardwareMicLagMs).coerceAtLeast(0L))
            }
        }
        if (delays.isEmpty()) return null
        val sorted = delays.sorted()
        val median = sorted[sorted.size / 2]
        val snapped = ((median + 7L) / 15L) * 15L
        return snapped.toInt().coerceIn(0, 450)
    }

    enum class VoiceTransition {
        STAYING,
        ENTERING_NEXT,
        LEAVING_NEXT,
        RESTING
    }

    data class SatbPredictiveStatus(
        val voiceIndex: Int,
        val shortName: String,
        val isEnabled: Boolean,
        val fitsNow: Boolean,
        val currentZone: VoiceZoneStatus,
        val fitsNext: Boolean,
        val nextZone: VoiceZoneStatus,
        val transition: VoiceTransition
    )

    data class NextModulationForecast(
        val nextRootMidi: Int?,
        val nextDirection: Int,
        val perVoice: List<SatbPredictiveStatus>,
        val summaryText: String,
        val alertLevel: AlertLevel
    )

    data class NextExerciseRecommendation(
        val headline: String,
        val rationale: String,
        val recommendationTip: String,
        val targetExercise: VocalExercise?,
        val coachAccuracyPct: Int? = null,
        val isNaturalCompletion: Boolean = true
    )

    private fun VoiceZoneStatus.isBridgeZone(): Boolean =
        this == VoiceZoneStatus.LOW_BRIDGE || this == VoiceZoneStatus.HIGH_BRIDGE

    /**
     * Canonical pedagogical sequence sorted by WarmupPhase.order (1..9) and catalog order,
     * preventing appended catalog variants (e.g. indices 14..20) from breaking phase progression.
     */
    fun pedagogicalSequence(exercises: List<VocalExercise>): List<VocalExercise> {
        val builtIn = exercises.filterNot { it.id.startsWith("custom_pat_") }
            .sortedWith(compareBy<VocalExercise>({ it.phase.order }, { it.index }))
        val custom = exercises.filter { it.id.startsWith("custom_pat_") }
            .sortedBy { it.index }
        return builtIn + custom
    }

    fun adjacentPedagogicalExercise(
        current: VocalExercise,
        allExercises: List<VocalExercise>,
        delta: Int
    ): VocalExercise? {
        if (delta == 0 || allExercises.isEmpty()) return null
        val isCustom = current.id.startsWith("custom_pat_")
        val pool = if (isCustom) {
            allExercises.filter { it.id.startsWith("custom_pat_") }.sortedBy { it.index }
        } else {
            allExercises.filterNot { it.id.startsWith("custom_pat_") }
                .sortedWith(compareBy<VocalExercise>({ it.phase.order }, { it.index }))
        }
        val pos = pool.indexOfFirst { it.id == current.id && it.index == current.index }
            .takeIf { it >= 0 }
            ?: pool.indexOfFirst { it.id == current.id }
        if (pos < 0) return null
        val nextPos = pos + delta
        return pool.getOrNull(nextPos)
    }

    fun recommendNextExercise(
        current: VocalExercise,
        allExercises: List<VocalExercise>,
        isDirectorView: Boolean,
        activeRegister: VocalRegister,
        coachAccuracyPct: Int? = null,
        isNaturalCompletion: Boolean = true
    ): NextExerciseRecommendation {
        fun byId(id: String): VocalExercise? = allExercises.firstOrNull { it.id == id }

        val targetId: String? = when (current.id) {
            "body_align" -> "breath_flow"
            "breath_flow" -> "sovt_lip_trill"
            "sovt_lip_trill", "sovt_fricative", "sovt_siren_5th" -> "onset_coordinated"
            "onset_coordinated" -> "resonance_nu"
            "resonance_nu", "resonance_round" -> "mix_descent_downhill"
            "mix_descent_downhill" -> "extension_sixth"
            "extension_sixth", "sovt_siren_8th" -> "extension_octave"
            "extension_octave", "extension_ng", "extension_rossini" -> "agility_scale"
            "agility_scale", "agility_staccato", "agility_diction" ->
                if (isDirectorView) "unification_chord" else "unification_vowels"
            "unification_vowels" -> if (isDirectorView) "unification_chord" else "cooldown_hum"
            "unification_chord", "onset_messa_di_voce" -> "cooldown_hum"
            "cooldown_hum" -> null
            else -> {
                val ordered = pedagogicalSequence(allExercises).filterNot { it.id.startsWith("custom_pat_") }
                ordered.firstOrNull { it.phase.order > current.phase.order }?.id
            }
        }

        val targetEx = targetId?.let { byId(it) }
            ?: if (current.phase == WarmupPhase.COOLDOWN) null
            else adjacentPedagogicalExercise(current, allExercises, +1)

        val accLabel = coachAccuracyPct?.let { " · $it% afinado" }.orEmpty()
        val headline = if (targetEx == null) {
            "Cierre vocal completado$accLabel"
        } else {
            "Fase ${current.phase.order} completada$accLabel"
        }

        val rationale = if (targetEx == null) {
            "El aparato fonador vuelve a su zona neutra y relajada tras completar el ciclo."
        } else {
            when {
                current.phase == WarmupPhase.BODY ->
                    "Con la postura alineada, el siguiente paso activa el apoyo respiratorio sin tensión cervical."
                current.phase == WarmupPhase.BREATH ->
                    "Con el flujo de aire estable, el encendido SOVT inicia la vibración con mínima presión."
                current.phase == WarmupPhase.SOVT ->
                    "Los pliegues ya están flexibles: ahora coordinamos un ataque limpio sobre consonante sonora."
                current.phase == WarmupPhase.ONSET ->
                    "El inicio está equilibrado; trasladamos esa claridad hacia la resonancia frontal en /n/."
                current.id == "resonance_nu" || current.id == "resonance_round" ->
                    "Antes de subir al pasaje, bajamos desde la voz ligera ('cuesta abajo') para evitar peso de pecho."
                current.id == "mix_descent_downhill" ->
                    "Con la mezcla conectada, ampliamos primero a 6ª mayor antes de abordar la octava completa."
                current.id == "extension_sixth" || current.id == "sovt_siren_8th" ->
                    "La entrada al pasaje ya está abierta; consolidamos el arpegio completo de octava."
                current.phase == WarmupPhase.EXTENSION ->
                    "Rango activado: pasamos a agilidad ligera para liberar mandíbula, lengua y precisión rítmica."
                current.phase == WarmupPhase.AGILITY ->
                    if (isDirectorView) {
                        "Con articulación ágil, unificamos afinación armónica y escucha vertical entre cuerdas."
                    } else {
                        "Con articulación suelta, unificamos el timbre de las cinco vocales puras."
                    }
                current.id == "unification_vowels" && isDirectorView ->
                    "Vocales igualadas: fijamos la afinación de terceras y quintas en acorde coral."
                current.phase == WarmupPhase.UNIFICATION ->
                    "Calentamiento principal logrado: un breve enfriamiento en /m/ deja la voz descansada."
                else ->
                    "Progresión sugerida hacia ${targetEx.phase.label} para consolidar el trabajo vocal."
            }
        }

        val tip = when {
            targetEx == null ->
                if (isDirectorView) {
                    "La voz queda lista para el repertorio o descanso final. Puedes guardar esta sesión en Biblioteca."
                } else {
                    "Hidrátate y evita forzar volumen tras el cierre."
                }
            coachAccuracyPct != null && coachAccuracyPct < 70 ->
                "Precisión media $coachAccuracyPct%: al iniciar «${targetEx.name}», reduce 4–6 BPM y fija un tono cómodo antes de modular."
            coachAccuracyPct != null && coachAccuracyPct >= 88 ->
                "Excelente precisión ($coachAccuracyPct%): avanza a «${targetEx.name}» manteniendo aire continuo y dinámica suave."
            activeRegister == VocalRegister.PASSAGGIO || activeRegister == VocalRegister.HEAD ->
                "Vienes de trabajar pasaje/cabeza: entra en «${targetEx.name}» con volumen mp y espacio vertical."
            current.usesSovtTimer ->
                "Mantén la misma sensación de aire fluido y garganta libre que lograste en el SOVT."
            else ->
                if (isDirectorView) targetEx.effectiveDirWatchOut else targetEx.avoid
        }

        return NextExerciseRecommendation(
            headline = headline,
            rationale = rationale,
            recommendationTip = tip,
            targetExercise = targetEx,
            coachAccuracyPct = coachAccuracyPct,
            isNaturalCompletion = isNaturalCompletion
        )
    }

    /**
     * Computes per-voice status and upcoming modulation transitions (Entra / Sale / Puente / Giro)
     * BEFORE the modulation occurs, emitting text only when a real change is imminent (anti-noise).
     */
    fun forecastNextModulation(
        rootMidi: Int,
        currentDirection: Int,
        stepSemitones: Int,
        sweepDirection: SweepDirection,
        bridgeEnabled: Boolean,
        voices: List<VoicePart>,
        satbEnabled: List<Boolean>,
        isDirectorView: Boolean,
        role: UserRole,
        guideMode: GuideVoiceMode,
        exercise: VocalExercise,
        lockPitch: Boolean,
        notation: NoteNotation = NoteNotation.LATIN
    ): NextModulationForecast {
        if (exercise.isGuidedOnly) {
            return NextModulationForecast(
                nextRootMidi = null,
                nextDirection = currentDirection,
                perVoice = emptyList(),
                summaryText = "",
                alertLevel = AlertLevel.INFO
            )
        }

        val preview = nextSweepRootPreview(
            rootMidi = rootMidi,
            currentDirection = currentDirection,
            stepSemitones = stepSemitones,
            sweepDirection = sweepDirection,
            bridgeEnabled = bridgeEnabled,
            voices = voices,
            satbEnabled = satbEnabled,
            isDirectorView = isDirectorView,
            role = role,
            guideMode = guideMode,
            exercise = exercise,
            lockPitch = lockPitch
        )

        if (preview == null) {
            val perVoice = voices.indices.map { i ->
                val v = voices[i]
                val enabled = satbEnabled.getOrElse(i) { false }
                val fitNow = enabled && fitsVoicePart(v, rootMidi, exercise, bridgeEnabled)
                val zoneNow = if (fitNow) zoneOfVoicePart(v, rootMidi, exercise, bridgeEnabled) else VoiceZoneStatus.OUT
                SatbPredictiveStatus(
                    voiceIndex = i,
                    shortName = v.shortName,
                    isEnabled = enabled,
                    fitsNow = fitNow,
                    currentZone = zoneNow,
                    fitsNext = fitNow,
                    nextZone = zoneNow,
                    transition = if (fitNow) VoiceTransition.STAYING else VoiceTransition.RESTING
                )
            }
            val anyNow = anyVoiceFits(
                rootMidi = rootMidi,
                voices = voices,
                satbEnabled = satbEnabled,
                isDirectorView = isDirectorView,
                role = role,
                guideMode = guideMode,
                exercise = exercise,
                bridgeEnabled = bridgeEnabled
            )
            val summary = if (!lockPitch && anyNow) {
                "Última repetición antes del fin de recorrido"
            } else {
                ""
            }
            return NextModulationForecast(
                nextRootMidi = null,
                nextDirection = currentDirection,
                perVoice = perVoice,
                summaryText = summary,
                alertLevel = AlertLevel.INFO
            )
        }

        val (nextRoot, nextDir) = preview
        val perVoice = voices.indices.map { i ->
            val v = voices[i]
            val enabled = satbEnabled.getOrElse(i) { false }
            val fitNow = enabled && fitsVoicePart(v, rootMidi, exercise, bridgeEnabled)
            val zoneNow = if (fitNow) zoneOfVoicePart(v, rootMidi, exercise, bridgeEnabled) else VoiceZoneStatus.OUT
            val fitNext = enabled && fitsVoicePart(v, nextRoot, exercise, bridgeEnabled)
            val zoneNext = if (fitNext) zoneOfVoicePart(v, nextRoot, exercise, bridgeEnabled) else VoiceZoneStatus.OUT
            val transition = when {
                !enabled -> VoiceTransition.RESTING
                !fitNow && fitNext -> VoiceTransition.ENTERING_NEXT
                fitNow && !fitNext -> VoiceTransition.LEAVING_NEXT
                fitNow && fitNext -> VoiceTransition.STAYING
                else -> VoiceTransition.RESTING
            }
            SatbPredictiveStatus(
                voiceIndex = i,
                shortName = v.shortName,
                isEnabled = enabled,
                fitsNow = fitNow,
                currentZone = zoneNow,
                fitsNext = fitNext,
                nextZone = zoneNext,
                transition = transition
            )
        }

        val turnedAround = currentDirection > 0 && nextDir < 0
        val arrow = if (nextDir > 0) "↑" else "↓"

        if (!isDirectorView) {
            val vi = role.voiceIndex ?: if (guideMode == GuideVoiceMode.WOMEN) 2 else 1
            val v = voices[vi]
            val zoneNow = zoneOfVoicePart(v, rootMidi, exercise, bridgeEnabled)
            val zoneNext = zoneOfVoicePart(v, nextRoot, exercise, bridgeEnabled)
            val nextLabel = "${NoteHelper.noteName(nextRoot + v.shift, notation)} $arrow"
            val parts = mutableListOf<String>()
            if (turnedAround) parts.add("Giro ↓")
            if (!zoneNow.isBridgeZone() && zoneNext.isBridgeZone()) parts.add("Entra tu puente")
            val text = if (parts.isEmpty()) "" else "Próx. $nextLabel: ${parts.joinToString(" · ")}"
            val level = if (turnedAround || parts.any { it.contains("puente") }) AlertLevel.WARN else AlertLevel.INFO
            return NextModulationForecast(nextRoot, nextDir, perVoice, text, level)
        }

        val entering = perVoice.filter { it.transition == VoiceTransition.ENTERING_NEXT }.map { it.shortName }
        val leaving = perVoice.filter { it.transition == VoiceTransition.LEAVING_NEXT }.map { it.shortName }
        val newBridge = perVoice.filter {
            it.transition == VoiceTransition.STAYING &&
                !it.currentZone.isBridgeZone() &&
                it.nextZone.isBridgeZone()
        }.map { it.shortName }

        val previewShift = when {
            perVoice.getOrNull(0)?.fitsNext == true || perVoice.getOrNull(1)?.fitsNext == true -> 0
            perVoice.getOrNull(2)?.fitsNext == true || perVoice.getOrNull(3)?.fitsNext == true -> 12
            else -> 0
        }
        val nextLabel = "${NoteHelper.noteName(nextRoot + previewShift, notation)} $arrow"
        val parts = mutableListOf<String>()
        if (turnedAround) parts.add("Giro ↓")
        if (entering.isNotEmpty()) parts.add("Entran ${entering.joinToString("/")}")
        if (leaving.isNotEmpty()) parts.add("Salen ${leaving.joinToString("/")}")
        if (newBridge.isNotEmpty()) parts.add("Puente ${newBridge.joinToString("/")}")

        val summaryText = if (parts.isEmpty()) "" else "Próx. $nextLabel: ${parts.joinToString(" · ")}"
        val alertLevel = when {
            leaving.isNotEmpty() -> AlertLevel.STOP
            turnedAround || newBridge.isNotEmpty() -> AlertLevel.WARN
            entering.isNotEmpty() -> AlertLevel.ENTER
            else -> AlertLevel.INFO
        }

        return NextModulationForecast(
            nextRootMidi = nextRoot,
            nextDirection = nextDir,
            perVoice = perVoice,
            summaryText = summaryText,
            alertLevel = alertLevel
        )
    }

    data class ResolvedEventPhonetics(
        val syllable: String,
        val vowel: String,
        val ipa: String,
        val isVowelModified: Boolean,
        val originalVowel: String
    )

    val syllableOverridePresets: List<Pair<String, String>> = listOf(
        "u" to "Solo «u»",
        "o" to "Solo «o»",
        "a" to "Solo «a»",
        "e" to "Solo «e»",
        "i" to "Solo «i»",
        "nu" to "«nu» (frontal)",
        "ma" to "«ma» (abierta)",
        "mmm" to "«mmm» (hum)",
        "brrr" to "«brrr» (SOVT)",
        "ng" to "«ng» (pasaje)"
    )

    fun resolveEventPhonetics(
        event: ExerciseEvent,
        rootMidi: Int,
        shift: Int,
        allowVowelMod: Boolean,
        passaggioZone: PassaggioZone?,
        activeRegister: VocalRegister,
        ipaPreference: VowelIpaPreference,
        syllableOverride: String?
    ): ResolvedEventPhonetics {
        val cleanOverride = syllableOverride?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanOverride != null) {
            return ResolvedEventPhonetics(
                syllable = cleanOverride,
                vowel = cleanOverride,
                ipa = "",
                isVowelModified = false,
                originalVowel = event.vowel
            )
        }

        val eventMidi = rootMidi + shift + (event.notes.firstOrNull() ?: 0)
        val abovePassaggio = if (passaggioZone != null) {
            eventMidi >= passaggioZone.firstPassaggioMidi
        } else {
            activeRegister == VocalRegister.PASSAGGIO || activeRegister == VocalRegister.HEAD
        }
        val modified = allowVowelMod &&
            abovePassaggio &&
            event.modVowel.isNotBlank() &&
            !event.modVowel.equals(event.vowel, ignoreCase = true)

        if (modified) {
            val modSyllable = when {
                event.syllable.equals(event.vowel, ignoreCase = true) -> event.modVowel
                event.syllable.endsWith(event.vowel, ignoreCase = true) && event.syllable.length > event.vowel.length ->
                    event.syllable.dropLast(event.vowel.length) + event.modVowel
                else -> event.modVowel
            }
            return ResolvedEventPhonetics(
                syllable = modSyllable,
                vowel = event.modVowel,
                ipa = "${event.vowel}→${event.modVowel} (pasaje)",
                isVowelModified = true,
                originalVowel = event.vowel
            )
        }

        return ResolvedEventPhonetics(
            syllable = event.syllable,
            vowel = event.vowel,
            ipa = event.displayIpa(ipaPreference),
            isVowelModified = false,
            originalVowel = event.vowel
        )
    }
}
