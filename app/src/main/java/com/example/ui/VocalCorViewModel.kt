package com.example.ui

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.ChoralSynthEngine
import com.example.audio.PitchDetectorEngine
import com.example.audio.PlaybackBridge
import com.example.audio.PlaybackForegroundService
import com.example.data.PreferencesRepository
import com.example.data.StoredSettings
import com.example.data.local.SessionRecordEntity
import com.example.data.local.VocalCorDatabase
import com.example.data.local.VocalCorLocalRepository
import com.example.model.AlertLevel
import com.example.model.AmbienceType
import com.example.model.AppTab
import com.example.model.ChoralCatalog
import com.example.model.ChordQuality
import com.example.model.CoachMode
import com.example.model.GuideVoiceMode
import com.example.model.NoteHelper
import com.example.model.NoteNotation
import com.example.model.RoutineShareCodec
import com.example.model.RoutineStep
import com.example.model.SweepDirection
import com.example.model.ThemeMode
import com.example.model.TimbreType
import com.example.model.TuningSystem
import com.example.model.UserRole
import com.example.model.VocalExercise
import com.example.model.VocalRegister
import com.example.model.VocalRoutine
import com.example.model.VoicePart
import com.example.model.VoiceZoneStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

enum class CuePhase { IDLE, BREATH, SING, LISTEN }
enum class CoachStatus { NEUTRAL, OK, UP, DOWN, OCT }
enum class VerdictState { NEUTRAL, OK, BAD }
enum class MicPurpose { TUNER, COACH, RANGE_TEST }

enum class EarInterval(val semitones: Int, val label: String, val shortLabel: String) {
    MINOR_2(1, "2ª menor", "2m"),
    MAJOR_2(2, "2ª mayor", "2M"),
    MINOR_3(3, "3ª menor", "3m"),
    MAJOR_3(4, "3ª mayor", "3M"),
    PERFECT_4(5, "4ª justa", "4J"),
    PERFECT_5(7, "5ª justa", "5J"),
    MAJOR_6(9, "6ª mayor", "6M"),
    OCTAVE(12, "Octava justa", "8J")
}

data class CoachSample(
    val beat: Float,
    val relOffset: Float,
    val diffSemitones: Float
)

data class VocalCorUiState(
    val activeTab: AppTab = AppTab.STUDIO,
    val showOnboarding: Boolean = false,
    val showToolsSheet: Boolean = false,
    val showControlsSheet: Boolean = false,
    val showPianoSheet: Boolean = false,
    val showChordPadSheet: Boolean = false,
    val showExercisePicker: Boolean = false,
    val showRootPicker: Boolean = false,
    val showCustomRoutineDialog: Boolean = false,
    val showImportRoutineDialog: Boolean = false,
    val shareRoutineTarget: VocalRoutine? = null,
    val isLecternMode: Boolean = false,
    val showPrivacyDialog: Boolean = false,
    val role: UserRole = UserRole.SOLO,
    val themeMode: ThemeMode = ThemeMode.AUTO,
    val noteNotation: NoteNotation = NoteNotation.LATIN,
    val timbre: TimbreType = TimbreType.PIANO,
    val ambience: AmbienceType = AmbienceType.ROOM,
    val tuningSystem: TuningSystem = TuningSystem.EQUAL,
    val customSoundFontName: String? = null,
    val customSoundFontSummary: String? = null,
    val a4Hz: Int = 440,
    val bpm: Int = 92,
    val exerciseIndex: Int = 0,
    val rootMidi: Int = 50,
    val chordPadRootMidi: Int = 48,
    val chordPadQuality: ChordQuality = ChordQuality.MAJOR,
    val sweepStartMidi: Int = 50,
    val sweepMinRoot: Int = 45,
    val sweepMaxRoot: Int = 57,
    val sweepHasReversedDown: Boolean = false,
    val sweepDirection: SweepDirection = SweepDirection.UP_DOWN,
    val currentDirection: Int = 1,
    val stepSemitones: Int = 1,
    val guideMode: GuideVoiceMode = GuideVoiceMode.MEN,
    val bridgeEnabled: Boolean = false,
    val cadenceEnabled: Boolean = true,
    val manualJumpAlert: Boolean = true,
    val hapticEnabled: Boolean = true,
    val accompanimentEnabled: Boolean = true,
    val guideMix: Float = 0.60f,
    val satbChordMode: Boolean = false,
    val backgroundPlaybackEnabled: Boolean = false,
    val showPiano: Boolean = false,
    val showSatb: Boolean = false,
    val showControls: Boolean = false,
    val pedagogyOpen: Boolean = false,
    val lockPitch: Boolean = false,
    val isPlaying: Boolean = false,
    val voices: List<VoicePart> = ChoralCatalog.defaultVoices,
    val satbEnabled: List<Boolean> = listOf(true, true, true, true),
    val litNotes: Set<Int> = emptySet(),
    val heldKeys: Set<Int> = emptySet(),
    val cueText: String = "Toca para empezar",
    val cuePhase: CuePhase = CuePhase.IDLE,
    val beatDotsActive: Int = -1,
    val activeSyllable: String = "BRRR",
    val melodyAnimActive: Boolean = false,
    val melodyCurrentBeat: Float = -1f,
    val melodyInSing: Boolean = false,
    val melodyPrepProgress: Float = 0f,
    val activeRoutine: VocalRoutine? = null,
    val routineStepIndex: Int = 0,
    val routineStepRepeatCount: Int = 0,
    val previewRoutine: VocalRoutine? = null,
    val customRoutines: List<VocalRoutine> = emptyList(),
    val sessionHistory: List<SessionRecordEntity> = emptyList(),
    val dirAlertText: String = "",
    val dirAlertLevel: AlertLevel = AlertLevel.INFO,
    val activeRegister: VocalRegister = VocalRegister.CHEST_MID,
    val registerSummary: String = VocalRegister.CHEST_MID.tip,
    val sweepCompletedCycle: Boolean = false,
    val coachEnabled: Boolean = false,
    val coachMode: CoachMode = CoachMode.CALL_RESPONSE,
    val coachText: String = "Canta cuando termine la guía",
    val coachArticulationFeedback: String? = null,
    val coachStatus: CoachStatus = CoachStatus.NEUTRAL,
    val coachSamples: List<CoachSample> = emptyList(),
    val hasSelfRecording: Boolean = false,
    val isPlayingSelfRecording: Boolean = false,
    val tunerTargetMidi: Int = 53,
    val tunerListenBeforeMeasure: Boolean = false,
    val tunerMicActive: Boolean = false,
    val tunerDemoActive: Boolean = false,
    val tunerMicStateLabel: String = "En espera",
    val tunerVuLevel: Float = 0f,
    val tunerCents: Float? = null,
    val tunerDetectedNote: String? = null,
    val tunerVibratoLabel: String? = null,
    val tunerScoopWarning: String? = null,
    val tunerHistory: List<Float?> = emptyList(),
    val tunerVerdictTitle: String = "Pulsa Micrófono",
    val tunerVerdictSubtitle: String = "Comprueba altura y octava.",
    val tunerVerdictState: VerdictState = VerdictState.NEUTRAL,
    val earRootMidi: Int = 55,
    val earTargetInterval: EarInterval = EarInterval.MAJOR_3,
    val earHarmonicMode: Boolean = false,
    val earLastGuess: EarInterval? = null,
    val earLastCorrect: Boolean? = null,
    val earTotalCount: Int = 0,
    val earCorrectCount: Int = 0,
    val earStreak: Int = 0,
    val rangeTestActive: Boolean = false,
    val rangeTestStep: Int = 1,
    val rangeTestLow: Int? = null,
    val rangeTestComfort: Int? = null,
    val rangeTestLiveNote: String = "Escuchando…",
    val rangeTestResultTitle: String? = null,
    val rangeTestResultSubtitle: String? = null
) {
    val currentExercise: VocalExercise get() = ChoralCatalog.exercises[exerciseIndex]
    val isDirectorView: Boolean get() = role == UserRole.DIRECTOR || showSatb
}

class VocalCorViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val prefsRepo = PreferencesRepository(appContext)
    private val localRepo = VocalCorLocalRepository(VocalCorDatabase.getInstance(appContext))
    private val synth = ChoralSynthEngine()
    private val pitchDetector = PitchDetectorEngine()

    private val _uiState = MutableStateFlow(VocalCorUiState())
    val uiState: StateFlow<VocalCorUiState> = _uiState.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private val _hapticEvents = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val hapticEvents: SharedFlow<Int> = _hapticEvents.asSharedFlow()

    private val _micPermissionRequests = MutableSharedFlow<MicPurpose>(extraBufferCapacity = 2)
    val micPermissionRequests: SharedFlow<MicPurpose> = _micPermissionRequests.asSharedFlow()

    private var sequenceJob: Job? = null
    private var animJob: Job? = null
    private var demoJob: Job? = null
    private var coachDemoJob: Job? = null
    private var previousRootForTransition: Int? = null
    private var runToken: Long = 0L

    private var coachListeningActive = false
    private var coachSingStartMs = 0L
    private var coachBeatDurationMs = 650f
    private var coachTotalBeats = 8f
    private var coachShift = 0
    private var coachSamplesInternal = mutableListOf<CoachSample>()
    private var rangeTestLastMidi: Int? = null
    private var tunerSmoothCents = 0f
    private val tunerTimedCents = ArrayDeque<Pair<Long, Float>>(48)
    private val tunerOnsetCents = mutableListOf<Float>()
    private var tunerInVoicedSegment = false
    private var tunerScoopDetected = false

    private val tapTimestamps = ArrayDeque<Long>(6)
    private var sessionStartMs: Long = 0L
    private var sessionAccuracySum: Int = 0
    private var sessionAccuracyCount: Int = 0

    private val _notificationPermissionRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 2)
    val notificationPermissionRequests: SharedFlow<Unit> = _notificationPermissionRequests.asSharedFlow()

    init {
        PlaybackBridge.onStopRequested = {
            viewModelScope.launch {
                if (_uiState.value.isPlaying) {
                    halt("Reproducción detenida.", hard = true)
                }
            }
        }
        viewModelScope.launch {
            localRepo.customRoutines.collect { custom ->
                _uiState.update { it.copy(customRoutines = custom) }
            }
        }
        viewModelScope.launch {
            localRepo.recentSessions.collect { history ->
                _uiState.update { it.copy(sessionHistory = history) }
            }
        }
        viewModelScope.launch {
            val saved = prefsRepo.settingsFlow.first()
            val hydratedVoices = ChoralCatalog.defaultVoices.mapIndexed { i, v ->
                v.copy(
                    loFull = saved.voiceLowBounds[i],
                    hiFull = saved.voiceHighBounds[i]
                )
            }
            _uiState.update { s ->
                val base = s.copy(
                    role = saved.role,
                    themeMode = saved.themeMode,
                    noteNotation = saved.noteNotation,
                    timbre = saved.timbre,
                    ambience = saved.ambience,
                    tuningSystem = saved.tuningSystem,
                    customSoundFontName = saved.customSoundFontName,
                    a4Hz = saved.a4Hz,
                    bpm = saved.bpm,
                    exerciseIndex = saved.exerciseIndex,
                    stepSemitones = saved.stepSemitones,
                    sweepDirection = saved.sweepDirection,
                    guideMode = saved.guideVoiceMode,
                    bridgeEnabled = saved.bridgeEnabled,
                    cadenceEnabled = saved.cadenceEnabled,
                    manualJumpAlert = saved.manualJumpAlert,
                    hapticEnabled = saved.hapticEnabled,
                    accompanimentEnabled = saved.accompanimentEnabled,
                    guideMix = saved.guideMix,
                    satbChordMode = saved.satbChordMode,
                    backgroundPlaybackEnabled = saved.backgroundPlaybackEnabled,
                    showPiano = saved.showPiano,
                    showSatb = saved.showSatb,
                    showControls = saved.showControls,
                    pedagogyOpen = saved.pedagogyOpen,
                    satbEnabled = saved.satbEnabled,
                    voices = hydratedVoices,
                    showOnboarding = !saved.onboardingCompleted
                )
                val comfort = comfortRootFor(base)
                val act = base.voices.mapIndexed { i, v -> base.satbEnabled[i] && fits(v, comfort, base) }
                val (aTxt, aLvl) = computeAlert(base, comfort, act, act, false)
                base.copy(
                    rootMidi = comfort,
                    chordPadRootMidi = (comfort / 12) * 12,
                    sweepStartMidi = comfort,
                    tunerTargetMidi = comfort + activeShift(base, comfort),
                    activeSyllable = base.currentExercise.events.firstOrNull()?.syllable ?: "BRRR",
                    dirAlertText = aTxt,
                    dirAlertLevel = aLvl
                ).withRangeBounds()
            }
            synth.setAmbience(saved.ambience)
            val sf2Res = withContext(Dispatchers.IO) { synth.initSoundFont(appContext) }
            if (sf2Res.loaded) {
                _uiState.update {
                    it.copy(
                        customSoundFontName = sf2Res.bankName ?: saved.customSoundFontName,
                        customSoundFontSummary = sf2Res.formatSummary()
                    )
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        PlaybackBridge.onStopRequested = null
        PlaybackForegroundService.stop(appContext)
        sequenceJob?.cancel()
        animJob?.cancel()
        demoJob?.cancel()
        coachDemoJob?.cancel()
        pitchDetector.clearCapturedAudio()
        pitchDetector.stop()
        synth.shutdown()
    }

    fun onAppPaused() {
        val s = _uiState.value
        val keepRunning = s.isPlaying && s.backgroundPlaybackEnabled
        if (!keepRunning) {
            synth.stopCapturedPcm()
            synth.releaseAll()
            if (s.isPlaying) {
                halt("Pausado al salir.", hard = true)
            }
            pitchDetector.clearCapturedAudio()
            _uiState.update { it.copy(hasSelfRecording = false, isPlayingSelfRecording = false) }
            stopMicInternal()
        } else {
            // Stop microphone only, keep audio synthesis running in background MediaSession service
            if (s.tunerMicActive || s.coachEnabled || s.rangeTestActive) {
                stopMicInternal()
            }
        }
    }

    private fun triggerHaptic(ms: Int = 10) {
        if (_uiState.value.hapticEnabled) _hapticEvents.tryEmit(ms)
    }

    private fun emitToast(msg: String) {
        _toastEvents.tryEmit(msg)
    }

    private fun persist(onboardingCompleted: Boolean = true) {
        val s = _uiState.value
        viewModelScope.launch {
            prefsRepo.saveSettings(
                StoredSettings(
                    role = s.role,
                    themeMode = s.themeMode,
                    noteNotation = s.noteNotation,
                    timbre = s.timbre,
                    ambience = s.ambience,
                    tuningSystem = s.tuningSystem,
                    a4Hz = s.a4Hz,
                    bpm = s.bpm,
                    exerciseIndex = s.exerciseIndex,
                    stepSemitones = s.stepSemitones,
                    sweepDirection = s.sweepDirection,
                    guideVoiceMode = s.guideMode,
                    bridgeEnabled = s.bridgeEnabled,
                    cadenceEnabled = s.cadenceEnabled,
                    manualJumpAlert = s.manualJumpAlert,
                    hapticEnabled = s.hapticEnabled,
                    accompanimentEnabled = s.accompanimentEnabled,
                    guideMix = s.guideMix,
                    satbChordMode = s.satbChordMode,
                    backgroundPlaybackEnabled = s.backgroundPlaybackEnabled,
                    showPiano = s.showPiano,
                    showSatb = s.showSatb,
                    showControls = s.showControls,
                    pedagogyOpen = s.pedagogyOpen,
                    satbEnabled = s.satbEnabled,
                    voiceLowBounds = s.voices.map { it.loFull },
                    voiceHighBounds = s.voices.map { it.hiFull },
                    customSoundFontName = s.customSoundFontName,
                    onboardingCompleted = onboardingCompleted
                )
            )
        }
    }

    private fun toneFreq(midi: Int, tonalRootMidi: Int, s: VocalCorUiState): Double {
        return NoteHelper.frequencyHzDouble(midi, s.a4Hz, s.tuningSystem, tonalRootMidi)
    }

    // --- Domain Helpers ---
    fun fits(v: VoicePart, root: Int, s: VocalCorUiState = _uiState.value): Boolean {
        val ex = s.currentExercise
        val lo = v.effectiveLo(s.bridgeEnabled)
        val hi = v.effectiveHi(s.bridgeEnabled)
        return root + v.shift + ex.minOffset >= lo && root + v.shift + ex.maxOffset <= hi
    }

    fun zoneOf(v: VoicePart, root: Int, s: VocalCorUiState = _uiState.value): VoiceZoneStatus {
        if (!fits(v, root, s)) return VoiceZoneStatus.OUT
        val ex = s.currentExercise
        if (root + v.shift + ex.minOffset < v.loComfort) return VoiceZoneStatus.LOW_BRIDGE
        if (root + v.shift + ex.maxOffset > v.hiComfort) return VoiceZoneStatus.HIGH_BRIDGE
        return VoiceZoneStatus.OK
    }

    fun anyFit(root: Int, s: VocalCorUiState = _uiState.value): Boolean {
        return when {
            s.isDirectorView -> s.voices.indices.any { i -> s.satbEnabled[i] && fits(s.voices[i], root, s) }
            s.role == UserRole.SOLO -> {
                if (s.guideMode == GuideVoiceMode.WOMEN) {
                    fits(s.voices[2], root, s) || fits(s.voices[3], root, s)
                } else {
                    fits(s.voices[0], root, s) || fits(s.voices[1], root, s)
                }
            }
            else -> {
                val vi = s.role.voiceIndex ?: 1
                fits(s.voices[vi], root, s)
            }
        }
    }

    fun activeShift(s: VocalCorUiState = _uiState.value, root: Int = s.rootMidi): Int {
        if (s.isDirectorView) {
            val men = (s.satbEnabled[0] && fits(s.voices[0], root, s)) ||
                (s.satbEnabled[1] && fits(s.voices[1], root, s))
            val wom = (s.satbEnabled[2] && fits(s.voices[2], root, s)) ||
                (s.satbEnabled[3] && fits(s.voices[3], root, s))
            if (s.guideMode == GuideVoiceMode.WOMEN && wom) return 12
            if (s.guideMode == GuideVoiceMode.MEN && men) return 0
            if (s.guideMode == GuideVoiceMode.BOTH) return if (men) 0 else 12
            return if (wom && !men) 12 else 0
        }
        return if (s.role == UserRole.SOLO) {
            if (s.guideMode == GuideVoiceMode.WOMEN) 12 else 0
        } else {
            s.voices[s.role.voiceIndex ?: 1].shift
        }
    }

    private fun minFittingRoot(s: VocalCorUiState): Int {
        for (m in NoteHelper.MIN_MIDI..NoteHelper.MAX_MIDI) {
            if (anyFit(m, s)) return m
        }
        return s.rootMidi
    }

    private fun maxFittingRoot(s: VocalCorUiState): Int {
        for (m in NoteHelper.MAX_MIDI downTo NoteHelper.MIN_MIDI) {
            if (anyFit(m, s)) return m
        }
        return s.rootMidi
    }

    private fun computeRegisterInfo(s: VocalCorUiState, root: Int = s.rootMidi): Pair<VocalRegister, String> {
        val ex = s.currentExercise
        val candidateIndices = when {
            s.isDirectorView -> s.voices.indices.filter { i -> s.satbEnabled[i] && fits(s.voices[i], root, s) }
            s.role == UserRole.SOLO -> {
                if (s.guideMode == GuideVoiceMode.WOMEN) listOf(2, 3).filter { fits(s.voices[it], root, s) }
                else listOf(0, 1).filter { fits(s.voices[it], root, s) }
            }
            else -> listOfNotNull(s.role.voiceIndex?.takeIf { fits(s.voices[it], root, s) })
        }
        if (candidateIndices.isEmpty()) {
            return VocalRegister.OUT_OF_RANGE to VocalRegister.OUT_OF_RANGE.tip
        }
        val activeVoices = candidateIndices.map { s.voices[it] }
        val highBridge = activeVoices.any { zoneOf(it, root, s) == VoiceZoneStatus.HIGH_BRIDGE }
        val lowBridge = activeVoices.any { zoneOf(it, root, s) == VoiceZoneStatus.LOW_BRIDGE }
        val headZone = activeVoices.any { v -> (root + v.shift + ex.maxOffset) > v.hiComfort + 2 }
        val mixZone = activeVoices.any { v -> (root + v.shift + ex.maxOffset) >= v.hiComfort - 2 }
        val chestLow = activeVoices.any { v -> (root + v.shift + ex.minOffset) <= v.loComfort + 3 }

        val register = when {
            headZone && s.bridgeEnabled -> VocalRegister.HEAD
            highBridge -> VocalRegister.PASSAGGIO
            mixZone -> VocalRegister.MIXED
            lowBridge || chestLow -> VocalRegister.CHEST_LOW
            else -> VocalRegister.CHEST_MID
        }
        val detail = if (s.isDirectorView) {
            val names = activeVoices.joinToString(", ") { it.shortName }
            "$names · ${register.tip}"
        } else {
            register.tip
        }
        return register to detail
    }

    private fun VocalCorUiState.withRangeBounds(): VocalCorUiState {
        val (reg, summary) = computeRegisterInfo(this, rootMidi)
        return copy(
            sweepMinRoot = minFittingRoot(this),
            sweepMaxRoot = maxFittingRoot(this),
            activeRegister = reg,
            registerSummary = summary
        )
    }

    private fun comfortRootFor(s: VocalCorUiState): Int {
        val ex = s.currentExercise
        if (s.isDirectorView) {
            // Find the shared choral sweet spot where active voices (including Bass!) overlap comfortably
            val activeVoices = s.voices.indices.filter { s.satbEnabled[it] }.map { s.voices[it] }
            if (activeVoices.isNotEmpty()) {
                val allFitRoots = (NoteHelper.MIN_MIDI..NoteHelper.MAX_MIDI).filter { root ->
                    activeVoices.all { v -> fits(v, root, s) }
                }
                if (allFitRoots.isNotEmpty()) {
                    val loR = allFitRoots.first()
                    val hiR = allFitRoots.last()
                    return (loR + ((hiR - loR) * 0.35f).roundToInt()).coerceIn(NoteHelper.MIN_MIDI, NoteHelper.MAX_MIDI)
                }
            }
            val firstIdx = s.satbEnabled.indexOfFirst { it }.coerceAtLeast(0)
            val v = s.voices[firstIdx]
            val loR = v.loComfort - v.shift - ex.minOffset
            val hiR = v.hiComfort - v.shift - ex.maxOffset
            return if (loR > hiR) {
                (v.loFull - v.shift - ex.minOffset).coerceIn(NoteHelper.MIN_MIDI, NoteHelper.MAX_MIDI)
            } else {
                (loR + ((hiR - loR) * 0.35f).roundToInt()).coerceIn(NoteHelper.MIN_MIDI, NoteHelper.MAX_MIDI)
            }
        }
        val v = when (s.role) {
            UserRole.SOLO -> if (s.guideMode == GuideVoiceMode.WOMEN) s.voices[2] else s.voices[1]
            else -> s.voices[s.role.voiceIndex ?: 1]
        }
        val loR = v.loComfort - v.shift - ex.minOffset
        val hiR = v.hiComfort - v.shift - ex.maxOffset
        return if (loR > hiR) {
            (v.loFull - v.shift - ex.minOffset).coerceIn(NoteHelper.MIN_MIDI, NoteHelper.MAX_MIDI)
        } else {
            (loR + ((hiR - loR) * 0.35f).roundToInt()).coerceIn(NoteHelper.MIN_MIDI, NoteHelper.MAX_MIDI)
        }
    }

    private fun computeAlert(
        s: VocalCorUiState,
        root: Int,
        prevAct: List<Boolean>,
        newAct: List<Boolean>,
        revDown: Boolean
    ): Pair<String, AlertLevel> {
        if (!s.isDirectorView) {
            val vi = s.role.voiceIndex
            if (vi != null) {
                return when (zoneOf(s.voices[vi], root, s)) {
                    VoiceZoneStatus.HIGH_BRIDGE -> "Puente: ${s.voices[vi].highBridgeMsg}" to AlertLevel.WARN
                    VoiceZoneStatus.LOW_BRIDGE -> "Puente: ${s.voices[vi].lowBridgeMsg}" to AlertLevel.WARN
                    else -> {
                        if (!s.bridgeEnabled && !anyFit(root + s.currentDirection * s.stepSemitones, s)) {
                            "Tope cómodo · Pulsa «+ Puente» si desean seguir" to AlertLevel.ENTER
                        } else {
                            "" to AlertLevel.INFO
                        }
                    }
                }
            }
            return "" to AlertLevel.INFO
        }

        if (revDown) return "Tope alcanzado · Comienza el descenso" to AlertLevel.WARN
        val hiBr = s.voices.indices.firstOrNull { i ->
            s.satbEnabled[i] && newAct[i] && zoneOf(s.voices[i], root, s) == VoiceZoneStatus.HIGH_BRIDGE
        }
        if (hiBr != null) return s.voices[hiBr].highBridgeMsg to AlertLevel.WARN

        val loBr = s.voices.indices.firstOrNull { i ->
            s.satbEnabled[i] && newAct[i] && zoneOf(s.voices[i], root, s) == VoiceZoneStatus.LOW_BRIDGE
        }
        if (loBr != null) return s.voices[loBr].lowBridgeMsg to AlertLevel.WARN

        val stopped = s.voices.indices.filter { i -> s.satbEnabled[i] && prevAct[i] && !newAct[i] }.map { s.voices[it].shortName }
        val entered = s.voices.indices.filter { i -> s.satbEnabled[i] && !prevAct[i] && newAct[i] }.map { s.voices[it].shortName }
        val still = s.voices.indices.filter { i -> s.satbEnabled[i] && newAct[i] }.map { s.voices[it].shortName }
        val nextR = root + s.currentDirection * s.stepSemitones

        if (!s.bridgeEnabled && !anyFit(nextR, s) && still.isNotEmpty()) {
            return "Tope cómodo · Toca «+ Puente» para extensión completa" to AlertLevel.ENTER
        }
        if (stopped.isNotEmpty()) {
            return "${stopped.joinToString(" y ")} descansan · Siguen: ${still.joinToString(", ")}" to AlertLevel.STOP
        }
        if (entered.isNotEmpty()) {
            return "Entran ${entered.joinToString(" y ")}" to AlertLevel.ENTER
        }
        if (still.size == 1) {
            return "Ensayo seccional: Solo ${still.first()}" to AlertLevel.INFO
        }
        return "Zona cómoda: ${still.joinToString(", ")}" to AlertLevel.INFO
    }

    // --- Navigation & Modals ---
    fun selectTab(tab: AppTab) {
        triggerHaptic(8)
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun openOnboarding() {
        _uiState.update { it.copy(showOnboarding = true) }
    }

    fun dismissOnboardingSkip() {
        setRole(UserRole.SOLO, applyDefaults = true)
        _uiState.update { it.copy(showOnboarding = false) }
        persist(onboardingCompleted = true)
    }

    fun pickOnboardingRole(role: UserRole) {
        triggerHaptic(12)
        setRole(role, applyDefaults = true)
        _uiState.update { it.copy(showOnboarding = false) }
        persist(onboardingCompleted = true)
    }

    fun openOnboardingRangeTest() {
        _uiState.update { it.copy(showOnboarding = false, activeTab = AppTab.TUNER) }
        persist(onboardingCompleted = true)
        requestRangeTest()
    }

    fun setShowToolsSheet(show: Boolean) {
        _uiState.update { it.copy(showToolsSheet = show) }
    }

    fun setShowControlsSheet(show: Boolean) {
        _uiState.update { it.copy(showControlsSheet = show) }
    }

    fun setShowPianoSheet(show: Boolean) {
        _uiState.update { it.copy(showPianoSheet = show) }
    }

    fun setShowChordPadSheet(show: Boolean) {
        _uiState.update { it.copy(showChordPadSheet = show) }
    }

    fun setShowImportRoutineDialog(show: Boolean) {
        _uiState.update { it.copy(showImportRoutineDialog = show) }
    }

    fun setShareRoutineTarget(routine: VocalRoutine?) {
        _uiState.update { it.copy(shareRoutineTarget = routine) }
    }

    fun setShowExercisePicker(show: Boolean) {
        _uiState.update { it.copy(showExercisePicker = show) }
    }

    fun setShowRootPicker(show: Boolean) {
        _uiState.update { it.copy(showRootPicker = show) }
    }

    fun setLecternMode(enabled: Boolean) {
        triggerHaptic()
        _uiState.update { it.copy(isLecternMode = enabled) }
    }

    fun setShowPrivacyDialog(show: Boolean) {
        _uiState.update { it.copy(showPrivacyDialog = show) }
    }

    fun previewRoleSample(role: UserRole) {
        triggerHaptic(8)
        val s = _uiState.value
        val sampleMidi = when (role) {
            UserRole.BASS -> 48      // Do3
            UserRole.TENOR -> 55     // Sol3
            UserRole.MEZZO -> 60     // Do4
            UserRole.SOPRANO -> 67   // Sol4
            else -> 57
        }
        synth.ensureStarted()
        synth.playScheduledTone(
            midi = sampleMidi,
            delaySec = 0.02f,
            durationSec = 0.95f,
            volume = 0.22f,
            a4Hz = s.a4Hz,
            timbre = s.timbre,
            isPad = false,
            freqHzOverride = toneFreq(sampleMidi, sampleMidi, s)
        )
    }

    // --- Role & Settings Actions ---
    fun setRole(role: UserRole, applyDefaults: Boolean = false) {
        _uiState.update { s ->
            var next = s.copy(role = role)
            when (role) {
                UserRole.DIRECTOR -> if (applyDefaults) {
                    next = next.copy(showSatb = true, showPiano = false, showControls = false, satbEnabled = listOf(true, true, true, true))
                }
                UserRole.SOLO -> if (applyDefaults) {
                    next = next.copy(showSatb = false, showPiano = false, showControls = false)
                }
                else -> {
                    val vi = role.voiceIndex ?: 1
                    next = next.copy(guideMode = if (vi >= 2) GuideVoiceMode.WOMEN else GuideVoiceMode.MEN)
                    if (applyDefaults) {
                        next = next.copy(showSatb = false, showPiano = false, showControls = false)
                    }
                }
            }
            val newRoot = if (!anyFit(next.rootMidi, next)) comfortRootFor(next) else next.rootMidi
            val newTune = newRoot + activeShift(next, newRoot)
            val act = next.voices.indices.map { i -> next.satbEnabled[i] && fits(next.voices[i], newRoot, next) }
            val (aTxt, aLvl) = computeAlert(next, newRoot, act, act, false)
            next.copy(
                rootMidi = newRoot,
                tunerTargetMidi = newTune,
                dirAlertText = aTxt,
                dirAlertLevel = aLvl
            ).withRangeBounds()
        }
        persist()
    }

    fun setThemeMode(mode: ThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
        persist()
    }

    fun setNoteNotation(notation: NoteNotation) {
        triggerHaptic(8)
        _uiState.update { it.copy(noteNotation = notation) }
        persist()
    }

    fun setTimbre(timbre: TimbreType) {
        _uiState.update { it.copy(timbre = timbre) }
        persist()
        if (!_uiState.value.isPlaying) playOnce()
    }

    fun setAmbience(ambience: AmbienceType) {
        synth.setAmbience(ambience)
        _uiState.update { it.copy(ambience = ambience) }
        persist()
    }

    fun setTuningSystem(tuning: TuningSystem) {
        triggerHaptic(8)
        _uiState.update { it.copy(tuningSystem = tuning) }
        persist()
        emitToast(
            if (tuning == TuningSystem.JUST) "Entonación justa activa (terceras y quintas puras)."
            else "Temperamento igual activo."
        )
    }

    fun importSoundFont(uri: Uri) {
        viewModelScope.launch {
            val displayName = withContext(Dispatchers.IO) {
                var name: String? = null
                try {
                    appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                        if (c.moveToFirst()) {
                            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                            if (idx >= 0) name = c.getString(idx)
                        }
                    }
                } catch (_: Throwable) {
                }
                name ?: uri.lastPathSegment
            }
            val result = withContext(Dispatchers.IO) {
                synth.importSoundFont(appContext, uri, displayName)
            }
            if (result.loaded) {
                val label = result.bankName ?: displayName ?: "Banco SF2"
                val summary = result.formatSummary()
                _uiState.update {
                    it.copy(
                        customSoundFontName = label,
                        customSoundFontSummary = summary
                    )
                }
                persist()
                emitToast("Banco «$label» cargado (${result.totalZones} zonas).")
            } else {
                emitToast(result.errorMessage ?: "No se pudo cargar el archivo .sf2.")
            }
        }
    }

    fun clearCustomSoundFont() {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) { synth.clearCustomSoundFont(appContext) }
            _uiState.update {
                it.copy(
                    customSoundFontName = if (res.loaded) res.bankName else null,
                    customSoundFontSummary = if (res.loaded) res.formatSummary() else null
                )
            }
            persist()
            emitToast("Motor acústico nativo restaurado.")
        }
    }

    fun setA4Hz(a4: Int) {
        _uiState.update { it.copy(a4Hz = a4) }
        persist()
        if (!_uiState.value.isPlaying) playOnce()
    }

    fun setBridgeEnabled(enabled: Boolean) {
        triggerHaptic()
        _uiState.update { s ->
            var next = s.copy(bridgeEnabled = enabled)
            if (!enabled && !anyFit(next.rootMidi, next)) {
                next = next.copy(rootMidi = comfortRootFor(next))
            }
            val act = next.voices.indices.map { i -> next.satbEnabled[i] && fits(next.voices[i], next.rootMidi, next) }
            val (aTxt, aLvl) = computeAlert(next, next.rootMidi, act, act, false)
            next.copy(dirAlertText = aTxt, dirAlertLevel = aLvl).withRangeBounds()
        }
        emitToast(if (enabled) "Puente activado: incluye graves profundos y agudos completos." else "Modo Cómodo: limitado al registro sin tensión.")
        persist()
    }

    fun togglePedagogy() {
        _uiState.update { it.copy(pedagogyOpen = !it.pedagogyOpen) }
        persist()
    }

    fun setSoloGuideVoice(mode: GuideVoiceMode) {
        triggerHaptic()
        _uiState.update { s ->
            var next = s.copy(guideMode = mode)
            if (!anyFit(next.rootMidi, next)) next = next.copy(rootMidi = comfortRootFor(next))
            next.copy(tunerTargetMidi = next.rootMidi + activeShift(next, next.rootMidi)).withRangeBounds()
        }
        persist()
    }

    fun toggleSatbVoice(voiceIndex: Int) {
        val current = _uiState.value.satbEnabled
        if (current[voiceIndex] && current.count { it } <= 1) {
            emitToast("Debe quedar al menos una cuerda activa.")
            return
        }
        triggerHaptic()
        _uiState.update { s ->
            val updated = s.satbEnabled.toMutableList().apply { this[voiceIndex] = !this[voiceIndex] }
            var next = s.copy(satbEnabled = updated)
            if (!anyFit(next.rootMidi, next)) next = next.copy(rootMidi = comfortRootFor(next))
            val act = next.voices.indices.map { i -> next.satbEnabled[i] && fits(next.voices[i], next.rootMidi, next) }
            val (aTxt, aLvl) = computeAlert(next, next.rootMidi, act, act, false)
            next.copy(dirAlertText = aTxt, dirAlertLevel = aLvl).withRangeBounds()
        }
        persist()
    }

    fun soloSatbVoice(voiceIndex: Int) {
        triggerHaptic(12)
        val current = _uiState.value.satbEnabled
        val isAlreadySolo = current[voiceIndex] && current.count { it } == 1
        val updated = if (isAlreadySolo) {
            listOf(true, true, true, true)
        } else {
            List(4) { it == voiceIndex }
        }
        _uiState.update { s ->
            var next = s.copy(satbEnabled = updated)
            if (!anyFit(next.rootMidi, next)) next = next.copy(rootMidi = comfortRootFor(next))
            val act = next.voices.indices.map { i -> next.satbEnabled[i] && fits(next.voices[i], next.rootMidi, next) }
            val (aTxt, aLvl) = computeAlert(next, next.rootMidi, act, act, false)
            next.copy(dirAlertText = aTxt, dirAlertLevel = aLvl).withRangeBounds()
        }
        emitToast(
            if (isAlreadySolo) "Todas las cuerdas SATB activas"
            else "Solo ${ _uiState.value.voices[voiceIndex].fullName }"
        )
        persist()
    }

    fun jumpToRootMidi(midi: Int) {
        triggerHaptic()
        val s = _uiState.value
        if (!anyFit(midi, s)) {
            emitToast("Fuera del rango activo. Activa «+ Puente» si deseas ampliar.")
            return
        }
        _uiState.update { it.copy(showRootPicker = false, sweepCompletedCycle = false) }
        setRootAndPlay(midi, s.rootMidi)
    }

    fun updateToolToggles(
        showPiano: Boolean = _uiState.value.showPiano,
        showSatb: Boolean = _uiState.value.showSatb,
        showControls: Boolean = _uiState.value.showControls,
        accompaniment: Boolean = _uiState.value.accompanimentEnabled,
        cadence: Boolean = _uiState.value.cadenceEnabled,
        manualAlert: Boolean = _uiState.value.manualJumpAlert,
        haptic: Boolean = _uiState.value.hapticEnabled
    ) {
        _uiState.update { s ->
            val next = s.copy(
                showPiano = showPiano,
                showSatb = showSatb,
                showControls = showControls,
                accompanimentEnabled = accompaniment,
                cadenceEnabled = cadence,
                manualJumpAlert = manualAlert,
                hapticEnabled = haptic
            )
            val act = next.voices.indices.map { i -> next.satbEnabled[i] && fits(next.voices[i], next.rootMidi, next) }
            val (aTxt, aLvl) = computeAlert(next, next.rootMidi, act, act, false)
            next.copy(dirAlertText = aTxt, dirAlertLevel = aLvl)
        }
        persist()
    }

    fun updateVoiceBound(voiceIndex: Int, newLo: Int? = null, newHi: Int? = null) {
        _uiState.update { s ->
            val updated = s.voices.toMutableList()
            val v = updated[voiceIndex]
            var lo = newLo ?: v.loFull
            var hi = newHi ?: v.hiFull
            if (newLo != null && lo >= hi) hi = (lo + 1).coerceAtMost(84)
            if (newHi != null && hi <= lo) lo = (hi - 1).coerceAtLeast(NoteHelper.MIN_MIDI)
            updated[voiceIndex] = v.copy(loFull = lo, hiFull = hi)
            s.copy(voices = updated)
        }
        persist()
    }

    fun restoreDefaultRanges() {
        _uiState.update { s ->
            val restored = s.voices.mapIndexed { i, v ->
                v.copy(loFull = ChoralCatalog.defaultVoices[i].loFull, hiFull = ChoralCatalog.defaultVoices[i].hiFull)
            }
            s.copy(voices = restored)
        }
        persist()
        emitToast("Rangos restaurados.")
    }

    fun selectExercise(index: Int) {
        _uiState.update { s ->
            val next = s.copy(
                exerciseIndex = index.coerceIn(0, ChoralCatalog.exercises.lastIndex),
                activeRoutine = null,
                routineStepIndex = 0,
                routineStepRepeatCount = 0,
                lockPitch = false,
                sweepHasReversedDown = (s.sweepDirection == SweepDirection.DOWN),
                sweepCompletedCycle = false,
                currentDirection = if (s.sweepDirection == SweepDirection.DOWN) -1 else 1
            )
            val comfort = comfortRootFor(next)
            val act = next.voices.indices.map { i -> next.satbEnabled[i] && fits(next.voices[i], comfort, next) }
            val (aTxt, aLvl) = computeAlert(next, comfort, act, act, false)
            next.copy(
                rootMidi = comfort,
                sweepStartMidi = comfort,
                tunerTargetMidi = comfort + activeShift(next, comfort),
                activeSyllable = next.currentExercise.events.firstOrNull()?.syllable ?: "BRRR",
                dirAlertText = aTxt,
                dirAlertLevel = aLvl
            ).withRangeBounds()
        }
        persist()
        if (_uiState.value.isPlaying) {
            sequenceJob?.cancel()
            launchCurrentPattern()
        } else {
            cancelSequence()
        }
    }

    fun setBpm(bpm: Int) {
        _uiState.update { it.copy(bpm = bpm.coerceIn(56, 152)) }
        persist()
    }

    fun setStepSemitones(step: Int) {
        _uiState.update { it.copy(stepSemitones = step) }
        persist()
    }

    fun setSweepDirection(dir: SweepDirection) {
        _uiState.update {
            it.copy(
                sweepDirection = dir,
                currentDirection = if (dir == SweepDirection.DOWN) -1 else 1,
                sweepHasReversedDown = (dir == SweepDirection.DOWN),
                sweepCompletedCycle = false
            )
        }
        persist()
    }

    fun setGuideMode(mode: GuideVoiceMode) {
        triggerHaptic()
        _uiState.update { it.copy(guideMode = mode) }
        persist()
    }

    fun setGuideMix(mix: Float) {
        _uiState.update { it.copy(guideMix = mix.coerceIn(0.15f, 0.95f)) }
        persist()
    }

    fun setSatbChordMode(enabled: Boolean) {
        triggerHaptic()
        _uiState.update { it.copy(satbChordMode = enabled) }
        persist()
        emitToast(if (enabled) "Acorde SATB a 4 voces activado." else "Guía al unísono / octava.")
    }

    fun setBackgroundPlaybackEnabled(enabled: Boolean) {
        triggerHaptic()
        _uiState.update { it.copy(backgroundPlaybackEnabled = enabled) }
        persist()
        if (enabled) {
            _notificationPermissionRequests.tryEmit(Unit)
            if (_uiState.value.isPlaying) {
                updateForegroundServiceNotification()
            }
        } else {
            PlaybackForegroundService.stop(appContext)
        }
    }

    fun tapTempo() {
        triggerHaptic(8)
        val now = SystemClock.elapsedRealtime()
        if (tapTimestamps.isNotEmpty() && now - tapTimestamps.last() > 2200L) {
            tapTimestamps.clear()
        }
        tapTimestamps.addLast(now)
        while (tapTimestamps.size > 5) tapTimestamps.removeFirst()
        if (tapTimestamps.size >= 2) {
            val span = (tapTimestamps.last() - tapTimestamps.first()).toFloat()
            val avgBeatMs = span / (tapTimestamps.size - 1)
            if (avgBeatMs > 250f) {
                val bpm = (60000f / avgBeatMs).roundToInt().coerceIn(56, 152)
                setBpm(bpm)
            }
        }
    }

    fun toggleLockPitch() {
        triggerHaptic()
        val locked = !_uiState.value.lockPitch
        _uiState.update { it.copy(lockPitch = locked) }
        if (locked) emitToast("Tono fijado.")
    }

    // --- Routines, Share Codec & Local DB ---
    fun setShowCustomRoutineDialog(show: Boolean) {
        _uiState.update { it.copy(showCustomRoutineDialog = show) }
    }

    fun exportRoutineShareCode(routine: VocalRoutine): String = RoutineShareCodec.encode(routine)

    fun importRoutineFromCode(rawCode: String): Boolean {
        val parsed = RoutineShareCodec.decode(rawCode)
        if (parsed == null) {
            emitToast("Código de rutina inválido o incompleto.")
            return false
        }
        triggerHaptic(12)
        viewModelScope.launch {
            localRepo.saveCustomRoutine(parsed.name, parsed.description, parsed.steps)
            _uiState.update { it.copy(showImportRoutineDialog = false) }
            emitToast("Rutina «${parsed.name}» importada.")
        }
        return true
    }

    fun saveCustomRoutine(name: String, description: String, steps: List<RoutineStep>) {
        if (name.isBlank() || steps.isEmpty()) return
        triggerHaptic(12)
        viewModelScope.launch {
            localRepo.saveCustomRoutine(name, description, steps)
            _uiState.update { it.copy(showCustomRoutineDialog = false) }
            emitToast("Rutina «${name.trim()}» guardada.")
        }
    }

    fun deleteCustomRoutine(routineId: String) {
        triggerHaptic(8)
        viewModelScope.launch {
            localRepo.deleteCustomRoutine(routineId)
            emitToast("Rutina personalizada eliminada.")
        }
    }

    // --- Instant SATB Chord Pad ("Mesa de Acordes") ---
    fun setChordPadRootMidi(midi: Int) {
        triggerHaptic(8)
        _uiState.update { it.copy(chordPadRootMidi = midi.coerceIn(36, 72)) }
        playChordPad()
    }

    fun setChordPadQuality(quality: ChordQuality) {
        triggerHaptic(8)
        _uiState.update { it.copy(chordPadQuality = quality) }
        playChordPad()
    }

    fun chordPadNotes(s: VocalCorUiState = _uiState.value): List<Int> {
        val root = s.chordPadRootMidi
        return s.voices.indices.map { idx ->
            val v = s.voices[idx]
            var n = root + s.chordPadQuality.intervals[idx]
            val lo = v.effectiveLo(s.bridgeEnabled)
            val hi = v.effectiveHi(s.bridgeEnabled)
            while (n < lo && n + 12 <= hi) n += 12
            while (n > hi && n - 12 >= lo) n -= 12
            n.coerceIn(NoteHelper.MIN_MIDI, NoteHelper.MAX_MIDI)
        }
    }

    fun playChordPad() {
        triggerHaptic(10)
        val s = _uiState.value
        val notes = chordPadNotes(s)
        val pans = floatArrayOf(-0.48f, -0.16f, 0.16f, 0.48f)
        val vol = 0.14f
        synth.ensureStarted()
        notes.forEachIndexed { idx, midi ->
            synth.playScheduledTone(
                midi = midi,
                delaySec = 0.02f + idx * 0.03f,
                durationSec = 2.0f,
                volume = vol,
                a4Hz = s.a4Hz,
                timbre = s.timbre,
                isPad = false,
                syllable = "AA",
                stereoPan = pans[idx],
                freqHzOverride = toneFreq(midi, s.chordPadRootMidi, s)
            )
        }
    }

    fun playChordVoicePad(voiceIndex: Int) {
        triggerHaptic(10)
        val s = _uiState.value
        val notes = chordPadNotes(s)
        val midi = notes.getOrElse(voiceIndex) { s.chordPadRootMidi }
        val pans = floatArrayOf(-0.45f, -0.15f, 0.15f, 0.45f)
        synth.ensureStarted()
        synth.playScheduledTone(
            midi = midi,
            delaySec = 0.02f,
            durationSec = 1.65f,
            volume = 0.24f,
            a4Hz = s.a4Hz,
            timbre = s.timbre,
            isPad = false,
            syllable = "OO",
            stereoPan = pans.getOrElse(voiceIndex) { 0f },
            freqHzOverride = toneFreq(midi, s.chordPadRootMidi, s)
        )
    }

    fun clearSessionHistory() {
        triggerHaptic(8)
        viewModelScope.launch {
            localRepo.clearHistory()
            emitToast("Historial de sesiones borrado.")
        }
    }

    fun openRoutinePreview(routine: VocalRoutine) {
        triggerHaptic()
        _uiState.update { it.copy(previewRoutine = routine) }
    }

    fun closeRoutinePreview() {
        _uiState.update { it.copy(previewRoutine = null) }
    }

    fun startRoutine(routine: VocalRoutine) {
        triggerHaptic(14)
        beginSessionTracking()
        _uiState.update { s ->
            val first = routine.steps.first()
            val prepared = applyRoutineStepToState(
                s.copy(
                    previewRoutine = null,
                    activeRoutine = routine,
                    routineStepIndex = 0,
                    routineStepRepeatCount = 0,
                    activeTab = AppTab.STUDIO,
                    isPlaying = true
                ),
                first,
                null
            )
            val act = prepared.voices.indices.map { i -> prepared.satbEnabled[i] && fits(prepared.voices[i], prepared.rootMidi, prepared) }
            val (aTxt, aLvl) = computeAlert(prepared, prepared.rootMidi, act, act, false)
            prepared.copy(dirAlertText = aTxt, dirAlertLevel = aLvl)
        }
        updateForegroundServiceNotification()
        launchCurrentPattern()
    }

    fun nextRoutineStep() {
        val s = _uiState.value
        val routine = s.activeRoutine ?: return
        val nextIdx = s.routineStepIndex + 1
        if (nextIdx >= routine.steps.size) {
            stopRoutine()
            halt("Rutina «${routine.name}» completada.", hard = true)
            return
        }
        sequenceJob?.cancel()
        val step = routine.steps[nextIdx]
        val prevRoot = s.rootMidi
        _uiState.update { curr ->
            val updated = applyRoutineStepToState(
                curr.copy(routineStepIndex = nextIdx, routineStepRepeatCount = 0),
                step,
                prevRoot
            )
            updated
        }
        if (s.manualJumpAlert && prevRoot != _uiState.value.rootMidi) {
            previousRootForTransition = prevRoot
        }
        launchCurrentPattern()
    }

    fun stopRoutine() {
        _uiState.update { it.copy(activeRoutine = null, routineStepIndex = 0, routineStepRepeatCount = 0) }
    }

    private fun applyRoutineStepToState(s: VocalCorUiState, step: RoutineStep, @Suppress("UNUSED_PARAMETER") prevRoot: Int?): VocalCorUiState {
        val next = s.copy(
            exerciseIndex = step.exerciseIndex,
            bpm = step.bpm,
            sweepDirection = step.mode,
            currentDirection = if (step.mode == SweepDirection.DOWN) -1 else 1,
            sweepHasReversedDown = (step.mode == SweepDirection.DOWN),
            routineStepRepeatCount = 0,
            lockPitch = false
        )
        val ex = next.currentExercise
        // Always start each new routine exercise in its comfortable central pitch instead of inheriting an extreme peak
        val nextR = comfortRootFor(next).coerceIn(NoteHelper.MIN_MIDI, NoteHelper.MAX_MIDI)
        return next.copy(
            rootMidi = nextR,
            sweepStartMidi = nextR,
            tunerTargetMidi = nextR + activeShift(next, nextR),
            activeSyllable = ex.events.firstOrNull()?.syllable ?: "BRRR"
        ).withRangeBounds()
    }

    // --- Playback Sequencer ---
    private fun beginSessionTracking() {
        if (sessionStartMs == 0L) {
            sessionStartMs = SystemClock.elapsedRealtime()
            sessionAccuracySum = 0
            sessionAccuracyCount = 0
        }
    }

    private fun finalizeSessionTrackingIfAny() {
        if (sessionStartMs == 0L) return
        val elapsedSec = ((SystemClock.elapsedRealtime() - sessionStartMs) / 1000L).toInt()
        val accAvg = if (sessionAccuracyCount > 0) (sessionAccuracySum / sessionAccuracyCount) else null
        sessionStartMs = 0L
        sessionAccuracySum = 0
        sessionAccuracyCount = 0
        if (elapsedSec < 10) return

        val s = _uiState.value
        val rootNote = NoteHelper.noteName(s.rootMidi + activeShift(s), s.noteNotation)
        val record = SessionRecordEntity(
            timestampMs = System.currentTimeMillis(),
            exerciseName = s.currentExercise.name,
            routineName = s.activeRoutine?.name,
            durationSec = elapsedSec,
            accuracyPct = accAvg,
            roleName = s.role.label,
            rootNoteName = rootNote
        )
        viewModelScope.launch {
            localRepo.recordSession(record)
        }
    }

    private fun updateForegroundServiceNotification() {
        val s = _uiState.value
        if (s.isPlaying && s.backgroundPlaybackEnabled) {
            val title = s.activeRoutine?.name ?: s.currentExercise.name
            val note = NoteHelper.noteName(s.rootMidi + activeShift(s), s.noteNotation)
            PlaybackForegroundService.startOrUpdate(
                appContext,
                title = title,
                subtitle = "$note · ${s.bpm} BPM"
            )
        }
    }

    fun togglePlay() {
        triggerHaptic()
        val s = _uiState.value
        if (s.isPlaying) {
            halt("", hard = true)
            return
        }
        if (!anyFit(s.rootMidi, s)) {
            emitToast("Ninguna voz activa alcanza esta nota.")
            return
        }
        beginSessionTracking()
        _uiState.update { curr ->
            val act = curr.voices.indices.map { i -> curr.satbEnabled[i] && fits(curr.voices[i], curr.rootMidi, curr) }
            val (aTxt, aLvl) = computeAlert(curr, curr.rootMidi, act, act, false)
            val canContinueCurrDir = anyFit(curr.rootMidi + curr.currentDirection * curr.stepSemitones, curr)
            val resumeDir = if (curr.sweepCompletedCycle || !canContinueCurrDir) {
                if (curr.sweepDirection == SweepDirection.DOWN) -1 else 1
            } else {
                curr.currentDirection
            }
            curr.copy(
                isPlaying = true,
                sweepStartMidi = curr.rootMidi,
                sweepHasReversedDown = if (curr.sweepCompletedCycle) (resumeDir < 0) else (curr.sweepHasReversedDown || resumeDir < 0),
                sweepCompletedCycle = false,
                currentDirection = resumeDir,
                dirAlertText = aTxt,
                dirAlertLevel = aLvl
            ).withRangeBounds()
        }
        updateForegroundServiceNotification()
        launchCurrentPattern()
    }

    fun playOnce() {
        triggerHaptic()
        val s = _uiState.value
        if (!anyFit(s.rootMidi, s)) {
            emitToast("Ninguna voz activa alcanza esta nota.")
            return
        }
        sequenceJob?.cancel()
        _uiState.update { it.copy(isPlaying = false) }
        launchCurrentPattern()
    }

    fun stepPitch(direction: Int) {
        triggerHaptic()
        val s = _uiState.value
        val candidate = s.rootMidi + direction * s.stepSemitones
        if (!anyFit(candidate, s)) {
            val edgeNote = NoteHelper.noteName(
                (if (direction > 0) maxFittingRoot(s) else minFittingRoot(s)) + activeShift(s),
                s.noteNotation
            )
            emitToast(
                if (direction > 0) "Tope agudo ($edgeNote). Activa «+ Puente» para extender."
                else "Tope grave ($edgeNote). Activa «+ Puente» para bajar más."
            )
            return
        }
        _uiState.update { curr ->
            curr.copy(
                currentDirection = if (direction < 0) -1 else 1,
                sweepHasReversedDown = if (direction < 0) true else curr.sweepHasReversedDown
            )
        }
        setRootAndPlay(candidate, s.rootMidi)
    }

    fun reverseHere() {
        triggerHaptic()
        val s = _uiState.value
        val newDir = if (s.currentDirection > 0) -1 else 1
        if (s.isPlaying) {
            val candidate = s.rootMidi + newDir * s.stepSemitones
            if (anyFit(candidate, s)) {
                _uiState.update {
                    it.copy(
                        currentDirection = newDir,
                        sweepHasReversedDown = (newDir < 0)
                    )
                }
                setRootAndPlay(candidate, s.rootMidi)
            } else {
                _uiState.update {
                    it.copy(
                        currentDirection = newDir,
                        sweepHasReversedDown = (newDir < 0),
                        dirAlertText = if (newDir < 0) "Bajando hacia el registro grave" else "Subiendo al registro agudo",
                        dirAlertLevel = AlertLevel.WARN
                    )
                }
            }
        } else {
            _uiState.update {
                it.copy(
                    sweepDirection = if (newDir < 0) SweepDirection.DOWN else SweepDirection.UP_DOWN,
                    currentDirection = newDir
                )
            }
            togglePlay()
        }
    }

    private fun satbChordNotes(s: VocalCorUiState, root: Int): List<Int> {
        val intervals = listOf(0, 7, 16, 12) // Bass root, Tenor 5th, Mezzo 3rd+8va, Soprano 8va
        return s.voices.indices.mapNotNull { idx ->
            if (!s.satbEnabled[idx]) return@mapNotNull null
            val v = s.voices[idx]
            var note = root + intervals[idx]
            val lo = v.effectiveLo(s.bridgeEnabled)
            val hi = v.effectiveHi(s.bridgeEnabled)
            while (note < lo && note + 12 <= hi) note += 12
            while (note > hi && note - 12 >= lo) note -= 12
            note.coerceIn(NoteHelper.MIN_MIDI, NoteHelper.MAX_MIDI)
        }
    }

    fun giveReferenceNote(customMidi: Int? = null): Long {
        val s = _uiState.value
        val wasPlaying = s.isPlaying && customMidi == null
        val m = customMidi ?: (s.rootMidi + activeShift(s))
        sequenceJob?.cancel()
        cancelSequence()
        // Never wipe currentDirection or pause permanently if user tapped "Nota" mid-warmup
        _uiState.update { it.copy(isPlaying = wasPlaying) }
        synth.ensureStarted()

        val token = ++runToken
        val isSatbChord = customMidi == null && s.isDirectorView && s.satbChordMode
        val isBoth = customMidi == null && !isSatbChord && s.isDirectorView && s.guideMode == GuideVoiceMode.BOTH
        val durationMs: Long

        if (isSatbChord) {
            val chordNotes = satbChordNotes(s, s.rootMidi).ifEmpty { listOf(m) }
            val pans = listOf(-0.48f, -0.16f, 0.16f, 0.48f)
            val perVol = (0.24f / kotlin.math.sqrt(chordNotes.size.toFloat())).coerceIn(0.08f, 0.22f)
            chordNotes.forEachIndexed { idx, note ->
                val delay = 0.06f + idx * 0.09f
                synth.playScheduledTone(
                    midi = note,
                    delaySec = delay,
                    durationSec = 1.75f - idx * 0.09f,
                    volume = perVol,
                    a4Hz = s.a4Hz,
                    timbre = s.timbre,
                    isPad = false,
                    syllable = s.currentExercise.events.firstOrNull()?.syllable ?: "AA",
                    stereoPan = pans.getOrElse(idx) { 0f },
                    freqHzOverride = toneFreq(note, s.rootMidi, s)
                )
            }
            durationMs = 1900L
            sequenceJob = viewModelScope.launch {
                delay(60)
                if (token != runToken) return@launch
                _uiState.update { it.copy(litNotes = chordNotes.toSet(), cueText = "Acorde SATB", cuePhase = CuePhase.SING) }
                delay(1840)
                if (token != runToken) return@launch
                if (wasPlaying && _uiState.value.isPlaying) {
                    launchCurrentPattern()
                } else {
                    _uiState.update { it.copy(litNotes = emptySet(), cueText = "Toca para empezar", cuePhase = CuePhase.IDLE) }
                }
            }
        } else if (isBoth) {
            synth.playScheduledTone(s.rootMidi, 0.08f, 1.4f, 0.24f, s.a4Hz, s.timbre, isPad = false, syllable = "AA", freqHzOverride = toneFreq(s.rootMidi, s.rootMidi, s))
            synth.playScheduledTone(s.rootMidi + 12, 1.68f, 1.4f, 0.24f, s.a4Hz, s.timbre, isPad = false, syllable = "AA", freqHzOverride = toneFreq(s.rootMidi + 12, s.rootMidi, s))
            durationMs = 3300L
            sequenceJob = viewModelScope.launch {
                delay(80)
                if (token != runToken) return@launch
                _uiState.update { it.copy(litNotes = setOf(s.rootMidi), cueText = "Nota hombres", cuePhase = CuePhase.SING) }
                delay(1600)
                if (token != runToken) return@launch
                _uiState.update { it.copy(litNotes = setOf(s.rootMidi + 12), cueText = "Nota mujeres", cuePhase = CuePhase.SING) }
                delay(1620)
                if (token != runToken) return@launch
                if (wasPlaying && _uiState.value.isPlaying) {
                    launchCurrentPattern()
                } else {
                    _uiState.update { it.copy(litNotes = emptySet(), cueText = "Toca para empezar", cuePhase = CuePhase.IDLE) }
                }
            }
        } else {
            synth.playScheduledTone(m, 0.08f, 1.6f, 0.24f, s.a4Hz, s.timbre, isPad = false, syllable = "AA", freqHzOverride = toneFreq(m, m, s))
            durationMs = 1750L
            sequenceJob = viewModelScope.launch {
                delay(80)
                if (token != runToken) return@launch
                _uiState.update { it.copy(litNotes = setOf(m), cueText = "Tono ${NoteHelper.noteName(m, it.noteNotation)}", cuePhase = CuePhase.SING) }
                delay(1670)
                if (token != runToken) return@launch
                if (wasPlaying && _uiState.value.isPlaying) {
                    launchCurrentPattern()
                } else {
                    _uiState.update { it.copy(litNotes = emptySet(), cueText = "Toca para empezar", cuePhase = CuePhase.IDLE) }
                }
            }
        }
        return durationMs
    }

    private fun setRootAndPlay(newRoot: Int, prevRoot: Int?) {
        val clamped = newRoot.coerceIn(NoteHelper.MIN_MIDI, NoteHelper.MAX_MIDI)
        _uiState.update { s ->
            val prevAct = s.voices.indices.map { i -> s.satbEnabled[i] && fits(s.voices[i], s.rootMidi, s) }
            val newAct = s.voices.indices.map { i -> s.satbEnabled[i] && fits(s.voices[i], clamped, s) }
            val (aTxt, aLvl) = computeAlert(s, clamped, prevAct, newAct, false)
            s.copy(
                rootMidi = clamped,
                tunerTargetMidi = clamped + activeShift(s, clamped),
                dirAlertText = aTxt,
                dirAlertLevel = aLvl
            ).withRangeBounds()
        }
        if (prevRoot != null && prevRoot != clamped && _uiState.value.manualJumpAlert) {
            previousRootForTransition = prevRoot
        }
        if (_uiState.value.isPlaying) {
            sequenceJob?.cancel()
            launchCurrentPattern()
        } else {
            playOnce()
        }
    }

    private fun halt(message: String, hard: Boolean) {
        runToken++
        sequenceJob?.cancel()
        if (hard) cancelSequence()
        PlaybackForegroundService.stop(appContext)
        finalizeSessionTrackingIfAny()
        _uiState.update { it.copy(isPlaying = false) }
        if (message.isNotEmpty()) emitToast(message)
    }

    private fun cancelSequence() {
        animJob?.cancel()
        synth.stopSequenceTones()
        coachListeningActive = false
        pitchDetector.setPhraseCaptureEnabled(false)
        _uiState.update {
            it.copy(
                litNotes = emptySet(),
                cueText = "Toca para empezar",
                cuePhase = CuePhase.IDLE,
                beatDotsActive = -1,
                melodyAnimActive = false,
                melodyCurrentBeat = -1f,
                melodyInSing = false,
                melodyPrepProgress = 0f
            )
        }
    }

    private fun launchCurrentPattern() {
        sequenceJob?.cancel()
        cancelSequence()
        synth.ensureStarted()

        val s = _uiState.value
        updateForegroundServiceNotification()
        val token = ++runToken
        val ex = s.currentExercise
        val act = s.voices.indices.map { i -> s.satbEnabled[i] && fits(s.voices[i], s.rootMidi, s) }
        val men = act[0] || act[1]
        val wom = act[2] || act[3]
        val layers = mutableListOf<Int>()
        if (s.isDirectorView) {
            when (s.guideMode) {
                GuideVoiceMode.BOTH -> {
                    if (men) layers.add(0)
                    if (wom) layers.add(12)
                }
                GuideVoiceMode.WOMEN -> layers.add(if (wom) 12 else 0)
                GuideVoiceMode.MEN -> layers.add(if (men) 0 else 12)
            }
        } else {
            layers.add(activeShift(s))
        }
        if (layers.isEmpty()) layers.add(0)

        val bt = 60f / s.bpm
        val lead = 0.06f
        val pre = previousRootForTransition
        previousRootForTransition = null
        val patBeats = ex.totalBeats
        val tailBeats = ex.tailBeats
        val polyDiv = kotlin.math.sqrt(layers.size.toFloat().coerceAtLeast(1f))
        val poBeats = if (pre != null) 4f else 2f

        val guideScale = (0.45f + s.guideMix * 0.90f).coerceIn(0.35f, 1.35f)
        val padScale = (1.45f - s.guideMix * 1.10f).coerceIn(0.30f, 1.45f)

        if (pre != null) {
            if (s.cadenceEnabled) {
                val sh = layers.first()
                var b0 = pre + sh
                while (b0 < 48) b0 += 12
                var b1 = s.rootMidi + sh
                while (b1 < 48) b1 += 12
                listOf(0, 7).forEach { iv -> synth.playScheduledTone(b0 + iv, lead, bt * 0.9f, (0.09f * padScale).coerceIn(0.02f, 0.16f), s.a4Hz, s.timbre, isPad = true, freqHzOverride = toneFreq(b0 + iv, b0, s)) }
                listOf(-5, 2, 5).forEach { iv -> synth.playScheduledTone(b1 + iv, lead + bt, bt * 0.9f, (0.09f * padScale).coerceIn(0.02f, 0.16f), s.a4Hz, s.timbre, isPad = true, freqHzOverride = toneFreq(b1 + iv, b1, s)) }
                listOf(0, 7, 12).forEach { iv -> synth.playScheduledTone(b1 + iv, lead + 2f * bt, bt * 1.5f, (0.10f * padScale).coerceIn(0.02f, 0.17f), s.a4Hz, s.timbre, isPad = true, freqHzOverride = toneFreq(b1 + iv, b1, s)) }
            } else {
                layers.forEach { sh ->
                    synth.playScheduledTone(pre + sh, lead, bt * 0.9f, (0.20f / polyDiv) * guideScale, s.a4Hz, s.timbre, isPad = false, syllable = "AA", freqHzOverride = toneFreq(pre + sh, pre + sh, s))
                    synth.playScheduledTone(s.rootMidi + sh, lead + 2f * bt, bt * 1.5f, (0.22f / polyDiv) * guideScale, s.a4Hz, s.timbre, isPad = false, syllable = "AA", freqHzOverride = toneFreq(s.rootMidi + sh, s.rootMidi + sh, s))
                }
            }
        } else {
            val sh = layers.first()
            var base = s.rootMidi + sh - 12
            while (base < 48) base += 12
            listOf(0, 7).forEach { iv -> synth.playScheduledTone(base + iv, lead, bt * 1.6f, (0.10f * padScale).coerceIn(0.02f, 0.17f), s.a4Hz, s.timbre, isPad = true, freqHzOverride = toneFreq(base + iv, base, s)) }
        }

        val poSec = poBeats * bt
        val isCR = s.coachEnabled && s.coachMode == CoachMode.CALL_RESPONSE

        if (s.accompanimentEnabled) {
            if (s.isDirectorView && s.satbChordMode) {
                val chord = satbChordNotes(s, s.rootMidi)
                val pans = listOf(-0.48f, -0.16f, 0.16f, 0.48f)
                val cVol = ((if (isCR) 0.05f else 0.065f) * padScale / kotlin.math.sqrt(chord.size.toFloat().coerceAtLeast(1f))).coerceIn(0.015f, 0.14f)
                chord.forEachIndexed { idx, n ->
                    synth.playScheduledTone(
                        midi = n,
                        delaySec = lead + poSec,
                        durationSec = patBeats * bt * 0.95f,
                        volume = cVol,
                        a4Hz = s.a4Hz,
                        timbre = s.timbre,
                        isPad = true,
                        stereoPan = pans.getOrElse(idx) { 0f },
                        freqHzOverride = toneFreq(n, s.rootMidi, s)
                    )
                }
            } else {
                var base = s.rootMidi + layers.first() - 12
                while (base < 48) base += 12
                val pVol = ((if (isCR) 0.06f else 0.075f) * padScale).coerceIn(0.015f, 0.15f)
                listOf(0, 7).forEach { iv ->
                    synth.playScheduledTone(base + iv, lead + poSec, patBeats * bt * 0.95f, pVol, s.a4Hz, s.timbre, isPad = true, freqHzOverride = toneFreq(base + iv, base, s))
                }
            }
        }

        var offB = 0f
        for (ev in ex.events) {
            val durSec = (ev.staccatoSecFactor ?: (ev.beats * 0.90f)) * bt
            val vol = ((0.22f / kotlin.math.sqrt(ev.notes.size.toFloat())) / polyDiv) * guideScale
            layers.forEach { sh ->
                ev.notes.forEach { n ->
                    val targetMidi = s.rootMidi + sh + n
                    synth.playScheduledTone(
                        midi = targetMidi,
                        delaySec = lead + poSec + offB * bt,
                        durationSec = durSec,
                        volume = vol,
                        a4Hz = s.a4Hz,
                        timbre = s.timbre,
                        isPad = false,
                        syllable = ev.syllable,
                        freqHzOverride = toneFreq(targetMidi, s.rootMidi + sh, s)
                    )
                }
            }
            offB += ev.beats
        }

        val breathB = 2f
        val totalAfterB = if (isCR) patBeats + breathB + patBeats + tailBeats else patBeats + tailBeats

        if (isCR) {
            var base = s.rootMidi + layers.first() - 12
            while (base < 48) base += 12
            synth.playScheduledTone(base, lead + poSec + (patBeats + breathB) * bt, bt * 0.8f, (0.06f * padScale).coerceIn(0.015f, 0.12f), s.a4Hz, s.timbre, isPad = true)
        }

        val startClockMs = SystemClock.elapsedRealtime()
        val tpMs = startClockMs + (lead * 1000f).toLong()
        val t0Ms = tpMs + (poSec * 1000f).toLong()
        val tSingMs = if (isCR) t0Ms + ((patBeats + breathB) * bt * 1000f).toLong() else t0Ms

        coachBeatDurationMs = bt * 1000f
        coachTotalBeats = patBeats
        coachShift = layers.first()
        coachSingStartMs = tSingMs

        animJob?.cancel()
        animJob = viewModelScope.launch {
            while (isActive && token == runToken) {
                val now = SystemClock.elapsedRealtime()
                val prepProg = if (now < t0Ms) ((now - tpMs).toFloat() / (poSec * 1000f).coerceAtLeast(100f)).coerceIn(0f, 1f) else 1f
                val curBeat = when {
                    isCR && now >= tSingMs -> (now - tSingMs) / coachBeatDurationMs
                    now >= t0Ms -> (now - t0Ms) / coachBeatDurationMs
                    else -> -1f
                }
                val inSing = (isCR && now >= tSingMs) || (!isCR && now >= t0Ms && s.coachEnabled)
                _uiState.update {
                    it.copy(
                        melodyAnimActive = true,
                        melodyPrepProgress = prepProg,
                        melodyCurrentBeat = curBeat,
                        melodyInSing = inSing
                    )
                }
                delay(28)
            }
        }

        sequenceJob = viewModelScope.launch {
            // Prep breath cues
            if (pre != null) {
                delay(((lead + 2f * bt) * 1000f).toLong())
                if (token != runToken) return@launch
                _uiState.update {
                    val lit = s.voices.indices.filter { i -> s.satbEnabled[i] && fits(s.voices[i], s.rootMidi, s) }.map { s.rootMidi + s.voices[it].shift }.toSet()
                    it.copy(cueText = "Respira… 1", cuePhase = CuePhase.BREATH, beatDotsActive = 0, litNotes = lit)
                }
                delay((bt * 1000f).toLong())
                if (token != runToken) return@launch
                _uiState.update { it.copy(cueText = "Respira… 2", cuePhase = CuePhase.BREATH, beatDotsActive = 1) }
                delay((bt * 1000f).toLong())
            } else {
                delay((lead * 1000f).toLong())
                if (token != runToken) return@launch
                _uiState.update { it.copy(cueText = "Respira… 1", cuePhase = CuePhase.BREATH, beatDotsActive = 0) }
                delay((bt * 1000f).toLong())
                if (token != runToken) return@launch
                _uiState.update { it.copy(cueText = "Respira… 2", cuePhase = CuePhase.BREATH, beatDotsActive = 1) }
                delay((bt * 1000f).toLong())
            }
            if (token != runToken) return@launch

            if (s.coachEnabled && !isCR) {
                coachSamplesInternal.clear()
                coachListeningActive = true
                if (s.coachMode != CoachMode.DEMO) {
                    pitchDetector.setPhraseCaptureEnabled(true, resetBuffer = true)
                }
                _uiState.update {
                    it.copy(
                        coachSamples = emptyList(),
                        coachStatus = CoachStatus.NEUTRAL,
                        coachText = "Escuchando tu voz…",
                        coachArticulationFeedback = null
                    )
                }
            }

            // Events
            for (ev in ex.events) {
                if (token != runToken) return@launch
                val lit = buildSet {
                    for (i in s.voices.indices) {
                        if (act[i]) ev.notes.forEach { n -> add(s.rootMidi + s.voices[i].shift + n) }
                    }
                }
                _uiState.update {
                    it.copy(
                        beatDotsActive = -1,
                        litNotes = lit,
                        activeSyllable = ev.syllable,
                        cueText = if (isCR) "Escucha" else "Canta",
                        cuePhase = CuePhase.SING
                    )
                }
                delay((ev.beats * bt * 1000f).toLong())
            }
            if (token != runToken) return@launch

            if (s.coachEnabled && !isCR) {
                coachListeningActive = false
                pitchDetector.setPhraseCaptureEnabled(false)
                summarizeCoach()
            }

            if (isCR) {
                _uiState.update { it.copy(litNotes = emptySet(), cueText = "Respira… 1", cuePhase = CuePhase.BREATH, beatDotsActive = 0) }
                delay((bt * 1000f).toLong())
                if (token != runToken) return@launch
                _uiState.update { it.copy(cueText = "Respira… 2", cuePhase = CuePhase.BREATH, beatDotsActive = 1) }
                delay((bt * 1000f).toLong())
                if (token != runToken) return@launch

                coachSamplesInternal.clear()
                coachListeningActive = true
                pitchDetector.setPhraseCaptureEnabled(true, resetBuffer = true)
                _uiState.update {
                    it.copy(
                        coachSamples = emptyList(),
                        coachStatus = CoachStatus.NEUTRAL,
                        coachText = "Tu turno: sigue la línea",
                        coachArticulationFeedback = null
                    )
                }

                for (ev in ex.events) {
                    if (token != runToken) return@launch
                    _uiState.update {
                        it.copy(
                            beatDotsActive = -1,
                            activeSyllable = ev.syllable,
                            cueText = "¡Canta!",
                            cuePhase = CuePhase.LISTEN
                        )
                    }
                    delay((ev.beats * bt * 1000f).toLong())
                }
                if (token != runToken) return@launch
                coachListeningActive = false
                pitchDetector.setPhraseCaptureEnabled(false)
                summarizeCoach()
            }

            _uiState.update {
                it.copy(
                    litNotes = emptySet(),
                    activeSyllable = ex.events.firstOrNull()?.syllable ?: "BRRR",
                    cueText = if (it.isPlaying) "Siguiente…" else "Toca para empezar",
                    cuePhase = CuePhase.IDLE
                )
            }
            delay((tailBeats * bt * 1000f).toLong())
            if (token != runToken) return@launch

            animJob?.cancel()
            _uiState.update { it.copy(melodyAnimActive = false, melodyCurrentBeat = -1f, melodyInSing = false) }

            if (_uiState.value.isPlaying) {
                advanceAutoSweep()
            }
        }
    }

    private fun advanceAutoSweep() {
        val s = _uiState.value
        if (!s.isPlaying) return
        val routine = s.activeRoutine
        var routineShouldReverseAtHalf = false
        if (routine != null) {
            val nextRepeat = s.routineStepRepeatCount + 1
            val currentStep = routine.steps[s.routineStepIndex]
            val ascentTarget = (currentStep.steps / 2).coerceAtLeast(1)
            if (currentStep.mode == SweepDirection.UP_DOWN && nextRepeat == ascentTarget && s.currentDirection > 0) {
                routineShouldReverseAtHalf = true
            }
            if (nextRepeat >= currentStep.steps) {
                val nextStepIdx = s.routineStepIndex + 1
                if (nextStepIdx >= routine.steps.size) {
                    stopRoutine()
                    halt("Rutina «${routine.name}» completada.", hard = true)
                    return
                }
                val prevR = s.rootMidi
                _uiState.update { curr ->
                    val updated = applyRoutineStepToState(
                        curr.copy(routineStepIndex = nextStepIdx, routineStepRepeatCount = 0),
                        routine.steps[nextStepIdx],
                        prevR
                    )
                    val act = updated.voices.indices.map { i -> updated.satbEnabled[i] && fits(updated.voices[i], updated.rootMidi, updated) }
                    val (aTxt, aLvl) = computeAlert(updated, updated.rootMidi, act, act, false)
                    updated.copy(dirAlertText = aTxt, dirAlertLevel = aLvl)
                }
                val nextExName = ChoralCatalog.exercises[routine.steps[nextStepIdx].exerciseIndex].name
                emitToast("Siguiente fase: $nextExName")
                if (s.manualJumpAlert && prevR != _uiState.value.rootMidi) previousRootForTransition = prevR
                launchCurrentPattern()
                return
            } else {
                _uiState.update { it.copy(routineStepRepeatCount = nextRepeat) }
            }
        }

        if (s.lockPitch) {
            previousRootForTransition = null
            launchCurrentPattern()
            return
        }

        val prevAct = s.voices.indices.map { i -> s.satbEnabled[i] && fits(s.voices[i], s.rootMidi, s) }
        var nextDir = s.currentDirection
        var hasReversed = s.sweepHasReversedDown
        var reversedDown = false
        var candidate = s.rootMidi + nextDir * s.stepSemitones

        if (routineShouldReverseAtHalf) {
            nextDir = -1
            hasReversed = true
            reversedDown = true
            candidate = s.rootMidi - s.stepSemitones
            if (!anyFit(candidate, s)) candidate = s.rootMidi
        } else if (nextDir > 0 && !anyFit(candidate, s)) {
            if (s.sweepDirection != SweepDirection.UP_DOWN) {
                _uiState.update { it.copy(sweepCompletedCycle = true) }
                halt("Recorrido agudo terminado.", hard = false)
                return
            }
            // Hit ceiling: turn around and descend ALL THE WAY through comfort zone down to Bass low notes!
            nextDir = -1
            hasReversed = true
            reversedDown = true
            candidate = s.rootMidi - s.stepSemitones
            if (!anyFit(candidate, s)) {
                _uiState.update { it.copy(sweepCompletedCycle = true) }
                halt("Recorrido terminado.", hard = false)
                return
            }
        } else if (nextDir < 0 && !anyFit(candidate, s)) {
            // Reached the real bottom of the active register (including Bass lows!) -> complete smoothly
            _uiState.update { it.copy(sweepCompletedCycle = true) }
            halt(
                if (hasReversed) "Calentamiento completo: agudos y graves recorridos."
                else "Descenso completo hasta el registro grave.",
                hard = false
            )
            return
        }

        val prevRoot = s.rootMidi
        if (s.manualJumpAlert) previousRootForTransition = prevRoot
        _uiState.update { curr ->
            val newAct = curr.voices.indices.map { i -> curr.satbEnabled[i] && fits(curr.voices[i], candidate, curr) }
            val next = curr.copy(
                rootMidi = candidate,
                currentDirection = nextDir,
                sweepHasReversedDown = hasReversed,
                tunerTargetMidi = candidate + activeShift(curr, candidate)
            ).withRangeBounds()
            val (aTxt, aLvl) = computeAlert(next, candidate, prevAct, newAct, reversedDown)
            next.copy(dirAlertText = aTxt, dirAlertLevel = aLvl)
        }
        launchCurrentPattern()
    }

    // --- Interactive Piano Keyboard ---
    fun onPianoKeyDown(pointerKey: String, midi: Int) {
        triggerHaptic(8)
        _uiState.update { it.copy(heldKeys = it.heldKeys + midi) }
        val s = _uiState.value
        synth.noteOn(pointerKey, listOf(midi), s.a4Hz, s.timbre, s.activeSyllable)
    }

    fun onPianoKeyUp(pointerKey: String, midi: Int) {
        _uiState.update { it.copy(heldKeys = it.heldKeys - midi) }
        synth.noteOff(pointerKey)
    }

    // --- Microphone, Coach, Tuner & Range Test ---
    fun requestToggleCoach() {
        triggerHaptic()
        if (_uiState.value.coachEnabled) {
            stopMicInternal()
            return
        }
        if (_uiState.value.coachMode == CoachMode.DEMO) {
            startCoachDemo()
            return
        }
        _micPermissionRequests.tryEmit(MicPurpose.COACH)
    }

    fun setCoachMode(mode: CoachMode) {
        val wasActive = _uiState.value.coachEnabled
        _uiState.update { it.copy(coachMode = mode) }
        if (wasActive) {
            stopMicInternal()
            if (mode == CoachMode.DEMO) startCoachDemo() else _micPermissionRequests.tryEmit(MicPurpose.COACH)
        }
    }

    fun requestToggleTunerMic() {
        triggerHaptic()
        if (_uiState.value.tunerMicActive) {
            stopMicInternal()
            return
        }
        _micPermissionRequests.tryEmit(MicPurpose.TUNER)
    }

    fun requestRangeTest() {
        triggerHaptic()
        _micPermissionRequests.tryEmit(MicPurpose.RANGE_TEST)
    }

    fun onMicPermissionGranted(purpose: MicPurpose) {
        when (purpose) {
            MicPurpose.COACH -> startCoachMic()
            MicPurpose.TUNER -> startTunerMic()
            MicPurpose.RANGE_TEST -> startRangeTestMic()
        }
    }

    fun onMicPermissionDenied(purpose: MicPurpose) {
        emitToast("Permiso de micrófono denegado. Puedes usar el modo Demo visual.")
        if (purpose == MicPurpose.TUNER) {
            _uiState.update {
                it.copy(
                    tunerMicStateLabel = "Sin permiso",
                    tunerVerdictState = VerdictState.BAD,
                    tunerVerdictTitle = "Micrófono bloqueado",
                    tunerVerdictSubtitle = "Concede el permiso de micrófono o pulsa Probar demo."
                )
            }
        }
    }

    private fun stopMicInternal() {
        demoJob?.cancel()
        demoJob = null
        coachDemoJob?.cancel()
        coachDemoJob = null
        pitchDetector.stop()
        coachListeningActive = false
        coachSamplesInternal.clear()
        rangeTestLastMidi = null
        tunerSmoothCents = 0f
        tunerTimedCents.clear()
        tunerOnsetCents.clear()
        tunerInVoicedSegment = false
        tunerScoopDetected = false

        _uiState.update {
            it.copy(
                coachEnabled = false,
                coachSamples = emptyList(),
                coachArticulationFeedback = null,
                hasSelfRecording = pitchDetector.hasCapturedAudio(),
                tunerMicActive = false,
                tunerDemoActive = false,
                tunerMicStateLabel = "En espera",
                tunerVuLevel = 0f,
                tunerCents = null,
                tunerDetectedNote = null,
                tunerVibratoLabel = null,
                tunerScoopWarning = null,
                tunerHistory = emptyList(),
                tunerVerdictTitle = "Pulsa Micrófono",
                tunerVerdictSubtitle = "Comprueba altura y octava.",
                tunerVerdictState = VerdictState.NEUTRAL,
                rangeTestActive = false
            )
        }
    }

    fun togglePlaySelfRecording() {
        triggerHaptic(10)
        if (_uiState.value.isPlayingSelfRecording) {
            synth.stopCapturedPcm()
            _uiState.update { it.copy(isPlayingSelfRecording = false) }
            return
        }
        val snapshot = pitchDetector.snapshotCapturedAudio()
        if (snapshot == null) {
            emitToast("Aún no hay audio reciente en memoria para reproducir.")
            _uiState.update { it.copy(hasSelfRecording = false) }
            return
        }
        if (_uiState.value.isPlaying) {
            halt("", hard = true)
        }
        if (_uiState.value.tunerMicActive || _uiState.value.coachEnabled) {
            stopMicInternal()
        }
        _uiState.update { it.copy(isPlayingSelfRecording = true) }
        val (pcm, sr) = snapshot
        synth.playCapturedPcm(pcm, sr) {
            _uiState.update { it.copy(isPlayingSelfRecording = false) }
        }
    }

    private fun startCoachDemo() {
        stopMicInternal()
        _uiState.update {
            it.copy(
                coachEnabled = true,
                coachMode = CoachMode.DEMO,
                coachStatus = CoachStatus.NEUTRAL,
                coachText = "Demo lista: pulsa Empezar o Repetir"
            )
        }
        coachDemoJob = viewModelScope.launch {
            while (isActive) {
                delay(60)
                if (!coachListeningActive || !_uiState.value.melodyAnimActive) continue
                val curBeat = (SystemClock.elapsedRealtime() - coachSingStartMs) / coachBeatDurationMs
                val ex = _uiState.value.currentExercise
                var acc = 0f
                val ev = ex.events.firstOrNull { e ->
                    val hit = curBeat >= acc && curBeat < acc + e.beats
                    acc += e.beats
                    hit
                } ?: continue
                val targetMidi = _uiState.value.rootMidi + coachShift + ev.notes.first() + sin(curBeat * 3f) * 0.12f
                val freq = _uiState.value.a4Hz * 2.0.pow((targetMidi - 69.0) / 12.0).toFloat()
                processCoachPitch(freq)
            }
        }
    }

    private fun startCoachMic() {
        stopMicInternal()
        _uiState.update {
            it.copy(
                coachEnabled = true,
                coachStatus = CoachStatus.NEUTRAL,
                coachText = "Evaluación lista: pulsa Empezar"
            )
        }
        pitchDetector.start(
            scope = viewModelScope,
            onReading = { reading ->
                if (reading.frequencyHz != null) {
                    processCoachPitch(reading.frequencyHz)
                }
            },
            onError = { err ->
                emitToast(err)
                stopMicInternal()
            }
        )
    }

    private fun processCoachPitch(freqHz: Float) {
        if (!coachListeningActive || !_uiState.value.melodyAnimActive) return
        val s = _uiState.value
        val curBeat = (SystemClock.elapsedRealtime() - coachSingStartMs) / coachBeatDurationMs
        if (curBeat < 0f || curBeat > coachTotalBeats) return

        var acc = 0f
        val ev = s.currentExercise.events.firstOrNull { e ->
            val hit = curBeat >= acc && curBeat < acc + e.beats
            acc += e.beats
            hit
        } ?: return

        val detectedMidi = NoteHelper.midiFromFrequency(freqHz, s.a4Hz).toFloat()
        val target = if (s.guideMode == GuideVoiceMode.BOTH && s.isDirectorView) {
            val tM = (s.rootMidi + ev.notes.first()).toFloat()
            val tW = (s.rootMidi + 12 + ev.notes.first()).toFloat()
            val eM = abs(detectedMidi - tM - 12f * ((detectedMidi - tM) / 12f).roundToInt())
            val eW = abs(detectedMidi - tW - 12f * ((detectedMidi - tW) / 12f).roundToInt())
            if (eM <= eW) tM else tW
        } else {
            (s.rootMidi + coachShift + ev.notes.first()).toFloat()
        }

        val diff = detectedMidi - target
        val oct = (diff / 12f).roundToInt()
        val rest = diff - oct * 12f

        coachSamplesInternal.add(CoachSample(curBeat, detectedMidi - (s.rootMidi + coachShift), diff))
        if (coachSamplesInternal.size > 220) coachSamplesInternal.removeAt(0)

        val sungName = NoteHelper.noteName(detectedMidi.roundToInt(), s.noteNotation)
        val (status, txt) = when {
            abs(diff) <= 0.35f -> CoachStatus.OK to "✓ Bien ($sungName)"
            oct != 0 && abs(rest) <= 0.45f -> CoachStatus.OCT to if (oct > 0) "▼ Canta ${abs(oct)} octava abajo" else "▲ Canta ${abs(oct)} octava arriba"
            diff < -0.35f -> CoachStatus.UP to "▲ Sube un poco ($sungName)"
            else -> CoachStatus.DOWN to "▼ Baja un poco ($sungName)"
        }
        _uiState.update {
            it.copy(
                coachSamples = coachSamplesInternal.toList(),
                coachStatus = status,
                coachText = txt
            )
        }
    }

    private fun summarizeCoach() {
        val samples = coachSamplesInternal.toList()
        val hasTake = pitchDetector.hasCapturedAudio()
        if (samples.isEmpty()) {
            _uiState.update {
                it.copy(
                    coachStatus = CoachStatus.NEUTRAL,
                    coachText = "No detecté voz clara (canta más cerca)",
                    coachArticulationFeedback = null,
                    hasSelfRecording = hasTake
                )
            }
            return
        }
        val okCnt = samples.count { abs(it.diffSemitones) <= 0.35f }
        val pct = ((okCnt.toFloat() / samples.size) * 100f).roundToInt()
        if (sessionStartMs > 0L) {
            sessionAccuracySum += pct
            sessionAccuracyCount++
        }
        val avgDiff = samples.sumOf { it.diffSemitones.toDouble() }.toFloat() / samples.size
        val hint = if (pct >= 80) {
            "¡Excelente afinación!"
        } else if (abs(avgDiff) > 0.6f) {
            if (avgDiff > 0) "Tendencia a quedar agudo" else "Tendencia a quedar un poco bajo"
        } else {
            "Buen camino, aire estable"
        }

        // Scoop & steadiness analysis across the sung phrase
        val early = samples.take(4)
        val mid = samples.drop(4).take(6)
        val hasScoop = early.size >= 3 && mid.size >= 3 &&
            early.map { it.diffSemitones }.average() < -0.30 &&
            (mid.map { it.diffSemitones }.average() - early.map { it.diffSemitones }.average()) > 0.25

        val deviations = samples.map { abs(it.diffSemitones - avgDiff) * 100f }
        val avgSpreadCents = deviations.average().toFloat()
        val artMsg = buildString {
            append(if (hasScoop) "Ataque con arrastre grave" else "Ataque limpio")
            append(" · ")
            append(if (avgSpreadCents < 18f) "Emisión muy estable" else if (avgSpreadCents < 38f) "Vibrato/movimiento natural" else "Oscilación amplia")
        }

        _uiState.update {
            it.copy(
                coachStatus = if (pct >= 75) CoachStatus.OK else CoachStatus.UP,
                coachText = "Frase: $pct% afinado · $hint",
                coachArticulationFeedback = artMsg,
                hasSelfRecording = hasTake
            )
        }
    }

    // --- Interval Ear Training ---
    fun setEarHarmonicMode(harmonic: Boolean) {
        triggerHaptic(8)
        _uiState.update { it.copy(earHarmonicMode = harmonic) }
        playEarInterval()
    }

    fun playEarInterval() {
        triggerHaptic(8)
        val s = _uiState.value
        val root = s.earRootMidi
        val top = root + s.earTargetInterval.semitones
        synth.ensureStarted()
        val fRoot = toneFreq(root, root, s)
        val fTop = toneFreq(top, root, s)
        if (s.earHarmonicMode) {
            synth.playScheduledTone(root, 0.04f, 1.35f, 0.20f, s.a4Hz, s.timbre, isPad = false, syllable = "AA", freqHzOverride = fRoot)
            synth.playScheduledTone(top, 0.04f, 1.35f, 0.20f, s.a4Hz, s.timbre, isPad = false, syllable = "AA", freqHzOverride = fTop)
        } else {
            synth.playScheduledTone(root, 0.04f, 0.68f, 0.22f, s.a4Hz, s.timbre, isPad = false, syllable = "AA", freqHzOverride = fRoot)
            synth.playScheduledTone(top, 0.76f, 0.90f, 0.22f, s.a4Hz, s.timbre, isPad = false, syllable = "AA", freqHzOverride = fTop)
        }
    }

    fun submitEarAnswer(guess: EarInterval) {
        val s = _uiState.value
        if (s.earLastGuess != null) return
        val correct = guess == s.earTargetInterval
        triggerHaptic(if (correct) 10 else 18)
        _uiState.update {
            it.copy(
                earLastGuess = guess,
                earLastCorrect = correct,
                earTotalCount = it.earTotalCount + 1,
                earCorrectCount = it.earCorrectCount + if (correct) 1 else 0,
                earStreak = if (correct) it.earStreak + 1 else 0
            )
        }
        playEarInterval()
    }

    fun nextEarQuestion() {
        triggerHaptic(8)
        val s = _uiState.value
        val shift = activeShift(s)
        val baseLo = (48 + shift).coerceIn(45, 64)
        val baseHi = (58 + shift).coerceIn(56, 72)
        val nextRoot = (baseLo..baseHi).random()
        val nextInterval = EarInterval.entries.random()
        _uiState.update {
            it.copy(
                earRootMidi = nextRoot,
                earTargetInterval = nextInterval,
                earLastGuess = null,
                earLastCorrect = null
            )
        }
        playEarInterval()
    }

    // --- Tuner ---
    fun stepTunerTarget(delta: Int) {
        triggerHaptic()
        _uiState.update {
            val next = (it.tunerTargetMidi + delta).coerceIn(NoteHelper.MIN_MIDI, NoteHelper.MAX_MIDI)
            it.copy(tunerTargetMidi = next)
        }
        if (_uiState.value.tunerMicActive || _uiState.value.tunerDemoActive) {
            updateTunerVerdict(null)
        }
    }

    fun setTunerListenBeforeMeasure(enabled: Boolean) {
        _uiState.update { it.copy(tunerListenBeforeMeasure = enabled) }
    }

    fun toggleTunerDemo() {
        if (_uiState.value.tunerDemoActive) {
            stopMicInternal()
            return
        }
        stopMicInternal()
        _uiState.update { it.copy(tunerDemoActive = true, tunerMicStateLabel = "Demo") }
        demoJob = viewModelScope.launch {
            var step = 0
            while (isActive && step <= 135) {
                step++
                val exp = _uiState.value.tunerTargetMidi
                val semOff = when {
                    step < 32 -> 12f + sin(step * 0.3f) * 0.12f
                    step < 65 -> -0.35f + sin(step * 0.25f) * 0.08f
                    else -> sin(step * 0.2f) * 0.06f
                }
                val freq = _uiState.value.a4Hz * 2.0.pow((exp + semOff - 69.0) / 12.0).toFloat()
                val vu = (0.45f + sin(step * 0.4f) * 0.18f).coerceIn(0f, 1f)
                _uiState.update { it.copy(tunerVuLevel = vu) }
                updateTunerVerdict(freq)
                delay(60)
            }
            stopMicInternal()
        }
    }

    private fun startTunerMic() {
        stopMicInternal()
        val s = _uiState.value
        val waitMs = if (s.tunerListenBeforeMeasure) giveReferenceNote(s.tunerTargetMidi) else 0L

        _uiState.update {
            it.copy(
                tunerMicActive = true,
                tunerMicStateLabel = "Activo",
                tunerVerdictState = VerdictState.NEUTRAL,
                tunerVerdictTitle = if (waitMs > 0) "Escucha ${NoteHelper.noteName(s.tunerTargetMidi, s.noteNotation)}…" else "Canta ${NoteHelper.noteName(s.tunerTargetMidi, s.noteNotation)}",
                tunerVerdictSubtitle = if (waitMs > 0) "Enseguida medimos tu voz" else "Micrófono activo…"
            )
        }

        val listenAfterElapsed = SystemClock.elapsedRealtime() + waitMs + 120L
        var captureArmed = false
        pitchDetector.start(
            scope = viewModelScope,
            onReading = { reading ->
                val vu = (reading.rmsLevel * 8.5f).coerceIn(0f, 1f)
                _uiState.update { it.copy(tunerVuLevel = vu) }
                if (SystemClock.elapsedRealtime() >= listenAfterElapsed) {
                    if (!captureArmed) {
                        captureArmed = true
                        pitchDetector.setPhraseCaptureEnabled(true, resetBuffer = true)
                    }
                    updateTunerVerdict(reading.frequencyHz)
                }
            },
            onError = { err ->
                emitToast(err)
                _uiState.update {
                    it.copy(
                        tunerMicActive = false,
                        tunerMicStateLabel = "Bloqueado",
                        tunerVerdictState = VerdictState.BAD,
                        tunerVerdictTitle = "Micrófono no disponible",
                        tunerVerdictSubtitle = err
                    )
                }
            }
        )
    }

    private fun updateTunerVerdict(freqHz: Float?) {
        val s = _uiState.value
        val exp = s.tunerTargetMidi
        if (freqHz == null) {
            tunerSmoothCents = 0f
            tunerTimedCents.clear()
            tunerOnsetCents.clear()
            tunerInVoicedSegment = false
            tunerScoopDetected = false
            val hist = (s.tunerHistory + null).takeLast(65)
            _uiState.update {
                it.copy(
                    tunerCents = null,
                    tunerDetectedNote = null,
                    tunerVibratoLabel = null,
                    tunerScoopWarning = null,
                    tunerHistory = hist,
                    hasSelfRecording = pitchDetector.hasCapturedAudio(),
                    tunerVerdictState = VerdictState.NEUTRAL,
                    tunerVerdictTitle = "Canta ${NoteHelper.noteName(exp, s.noteNotation)}",
                    tunerVerdictSubtitle = "Te escucho en vivo…"
                )
            }
            return
        }

        val d = NoteHelper.midiFromFrequency(freqHz, s.a4Hz)
        val diff = d - exp
        val oct = (diff / 12.0).roundToInt()
        val rest = diff - oct * 12.0
        val cents = ((d - d.roundToInt()) * 100.0).roundToInt()
        val sung = NoteHelper.noteName(d.roundToInt(), s.noteNotation)
        val rawCents = (rest * 100.0).toFloat()
        tunerSmoothCents += (rawCents - tunerSmoothCents) * 0.35f
        val hist = (s.tunerHistory + tunerSmoothCents.coerceIn(-55f, 55f)).takeLast(65)

        // Track Vibrato & Onset Scooping
        val nowMs = SystemClock.elapsedRealtime()
        if (!tunerInVoicedSegment) {
            tunerInVoicedSegment = true
            tunerOnsetCents.clear()
            tunerScoopDetected = false
        }
        if (tunerOnsetCents.size < 14) {
            tunerOnsetCents.add(rawCents)
            if (tunerOnsetCents.size >= 10 && !tunerScoopDetected) {
                val earlyAvg = tunerOnsetCents.take(3).average()
                val settledAvg = tunerOnsetCents.slice(6 until tunerOnsetCents.size).average()
                if (earlyAvg < -28.0 && (settledAvg - earlyAvg) >= 22.0) {
                    tunerScoopDetected = true
                }
            }
        }

        tunerTimedCents.addLast(nowMs to rawCents)
        while (tunerTimedCents.size > 44 || (tunerTimedCents.isNotEmpty() && nowMs - tunerTimedCents.first().first > 1350L)) {
            tunerTimedCents.removeFirst()
        }

        val vibLabel = if (tunerTimedCents.size >= 16) {
            val vals = tunerTimedCents.map { it.second }
            val mean = vals.average().toFloat()
            val extent = (vals.map { abs(it - mean) }.average().toFloat() * 1.41f)
            var crossings = 0
            for (i in 1 until vals.size) {
                if ((vals[i - 1] - mean) * (vals[i] - mean) < 0f) crossings++
            }
            val spanSec = ((tunerTimedCents.last().first - tunerTimedCents.first().first) / 1000f).coerceAtLeast(0.3f)
            val rateHz = (crossings / 2f) / spanSec
            when {
                extent < 11f -> "Voz recta / estable"
                rateHz in 4.0f..7.8f && extent in 11f..68f ->
                    "Vibrato ${String.format("%.1f", rateHz)} Hz (±${extent.roundToInt()}¢)"
                else -> "Oscilación (±${extent.roundToInt()}¢)"
            }
        } else {
            null
        }

        val (state, title) = when {
            abs(diff) <= 0.55 -> VerdictState.OK to "✓ Afinación correcta (${if (cents >= 0) "+" else ""}$cents cents)"
            oct != 0 && abs(rest) <= 0.55 -> {
                val oTxt = if (abs(oct) == 1) "Una octava" else "${abs(oct)} octavas"
                VerdictState.BAD to if (oct > 0) "▼ $oTxt arriba: canta más grave" else "▲ $oTxt abajo: canta más agudo"
            }
            else -> {
                val q = diff.roundToInt()
                val msg = if (abs(q) <= 6) {
                    "${if (q > 0) "▼" else "▲"} ${abs(q)} semitono${if (abs(q) == 1) "" else "s"} ${if (q > 0) "arriba" else "abajo"}"
                } else {
                    "Nota alejada"
                }
                VerdictState.NEUTRAL to msg
            }
        }

        _uiState.update {
            it.copy(
                tunerCents = rawCents,
                tunerDetectedNote = sung,
                tunerVibratoLabel = vibLabel,
                tunerScoopWarning = if (tunerScoopDetected) "Ataque con arrastre grave (scoop)" else null,
                tunerHistory = hist,
                hasSelfRecording = pitchDetector.hasCapturedAudio(),
                tunerVerdictState = state,
                tunerVerdictTitle = title,
                tunerVerdictSubtitle = "Cantas $sung (${freqHz.roundToInt()} Hz) · Objetivo ${NoteHelper.noteName(exp, s.noteNotation)}"
            )
        }
    }

    // --- 3-Step Vocal Range Test ---
    private fun startRangeTestMic() {
        stopMicInternal()
        rangeTestLastMidi = null
        _uiState.update {
            it.copy(
                rangeTestActive = true,
                rangeTestStep = 1,
                rangeTestLow = null,
                rangeTestComfort = null,
                rangeTestLiveNote = "Escuchando…",
                rangeTestResultTitle = null,
                rangeTestResultSubtitle = null,
                tunerMicStateLabel = "Test vocal"
            )
        }
        pitchDetector.start(
            scope = viewModelScope,
            onReading = { reading ->
                val vu = (reading.rmsLevel * 8.5f).coerceIn(0f, 1f)
                _uiState.update { it.copy(tunerVuLevel = vu) }
                if (reading.frequencyHz != null) {
                    val m = NoteHelper.midiFromFrequency(reading.frequencyHz, _uiState.value.a4Hz).roundToInt()
                    rangeTestLastMidi = m
                    _uiState.update { it.copy(rangeTestLiveNote = "Detectado: ${NoteHelper.noteName(m, it.noteNotation)}") }
                }
            },
            onError = { err ->
                emitToast(err)
                stopMicInternal()
            }
        )
    }

    fun captureRangeStep() {
        val captured = rangeTestLastMidi
        if (captured == null) {
            emitToast("Canta primero una nota sostenida.")
            return
        }
        triggerHaptic(14)
        val s = _uiState.value
        when (s.rangeTestStep) {
            1 -> {
                rangeTestLastMidi = null
                _uiState.update { it.copy(rangeTestLow = captured, rangeTestStep = 2, rangeTestLiveNote = "Escuchando…") }
            }
            2 -> {
                rangeTestLastMidi = null
                _uiState.update { it.copy(rangeTestComfort = captured, rangeTestStep = 3, rangeTestLiveNote = "Escuchando…") }
            }
            else -> {
                val lo = s.rangeTestLow ?: captured
                val comf = s.rangeTestComfort ?: captured
                val hi = captured.coerceAtLeast(lo + 6)
                val classification = ChoralCatalog.classifyVoice(lo, comf, hi)
                val vi = classification.satbIndex

                _uiState.update { curr ->
                    val updatedVoices = curr.voices.toMutableList()
                    val def = ChoralCatalog.defaultVoices[vi]
                    updatedVoices[vi] = updatedVoices[vi].copy(
                        loFull = minOf(lo, def.loFull).coerceAtLeast(NoteHelper.MIN_MIDI),
                        hiFull = maxOf(hi, def.hiFull).coerceAtMost(84)
                    )
                    curr.copy(voices = updatedVoices)
                }
                stopMicInternal()
                _uiState.update {
                    it.copy(
                        rangeTestResultTitle = "Tu perfil: ${classification.profileName}",
                        rangeTestResultSubtitle = "Cuerda coral: ${_uiState.value.voices[vi].fullName} (Grave ${NoteHelper.noteName(lo, it.noteNotation)} · Centro ${NoteHelper.noteName(comf, it.noteNotation)} · Agudo ${NoteHelper.noteName(hi, it.noteNotation)})"
                    )
                }
                setRole(classification.role, applyDefaults = false)
                emitToast("Perfil: ${classification.profileName} → ${_uiState.value.voices[vi].fullName}")
            }
        }
    }

    fun cancelRangeTest() {
        stopMicInternal()
    }
}
