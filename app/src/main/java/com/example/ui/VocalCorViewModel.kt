package com.example.ui

import android.app.Application
import android.net.Uri
import android.os.SystemClock
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.BluetoothAudioController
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
import com.example.model.BreathPhase
import com.example.model.ChoralCatalog
import com.example.model.ChoralMethodology
import com.example.model.ChordQuality
import com.example.model.CoachMode
import com.example.model.DirectorFocus
import com.example.model.ExerciseStyle
import com.example.model.GuideVoiceMode
import com.example.model.NoteHelper
import com.example.model.NoteNotation
import com.example.model.PassaggioZone
import com.example.model.RoutineShareCodec
import com.example.model.RoutineStep
import com.example.model.SweepDirection
import com.example.model.ThemeMode
import com.example.model.TimbreType
import com.example.model.TunerConfidence
import com.example.model.TuningSystem
import com.example.model.UserRole
import com.example.model.VocalExercise
import com.example.model.VocalRegister
import com.example.model.VocalRoutine
import com.example.model.VoicePart
import com.example.model.VoiceZoneStatus
import com.example.model.VowelIpaPreference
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
    val directorFocus: DirectorFocus = DirectorFocus.ALL,
    val soloVoiceIndex: Int? = null,
    val welcomeChimeEnabled: Boolean = true,
    val lastWelcomeChimeMs: Long = 0L,
    val wideStereoChoirEnabled: Boolean = true,
    val portamentoEnabled: Boolean = true,
    val breathPulseAudioEnabled: Boolean = true,
    val settingsLoaded: Boolean = false,
    val introIsCinematic: Boolean = false,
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
    val beatDotsTotal: Int = 2,
    val activeSyllable: String = "BRRR",
    val melodyAnimActive: Boolean = false,
    val melodyCurrentBeat: Float = -1f,
    val melodyInSing: Boolean = false,
    val melodyPrepProgress: Float = 0f,
    val studioSoundLevel: Float = 0f,
    val replayIntroTrigger: Int = 0,
    val celebrationTrigger: Int = 0,
    val celebrationMessage: String? = null,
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
    val rangeTestResultSubtitle: String? = null,
    // Parámetros pedagógicos y de afinación («Partitura de ensayo»)
    val tunerToleranceCents: Int = 20,
    val tunerShowAfterPhrase: Boolean = false,
    val tunerConfidence: TunerConfidence = TunerConfidence.HIGH,
    val tunerDriftCents: Float? = null,
    val tunerNoteAccuracyCents: Float? = null,
    val tunerDelayedSummaryText: String? = null,
    val tunerTimeSeries: List<Pair<Long, Float?>> = emptyList(),
    val sovtDurationSec: Int = 75,
    val showEvidenceLevel: Boolean = false,
    val vowelIpaPreference: VowelIpaPreference = VowelIpaPreference.PURE_ES,
    val vowelModificationEnabled: Boolean = false,
    val passaggioZones: List<PassaggioZone> = ChoralCatalog.defaultPassaggioZones,
    val guidedTimerRemainingSec: Int = 0,
    val guidedTimerTotalSec: Int = 0,
    // Corneta Bluetooth, pausa de director y ciclo respiratorio personalizable
    val bluetoothSpeakerMode: Boolean = false,
    val monoSpeakerOutput: Boolean = false,
    val bluetoothLatencyMs: Int = 180,
    val bluetoothOutputDetected: Boolean = false,
    val directorStepPauseEnabled: Boolean = true,
    val routineWaitingForDirector: Boolean = false,
    val breathInhaleBeats: Int = 4,
    val breathHoldBeats: Int = 2,
    val breathExhaleBeats: Int = 4,
    val breathRestBeats: Int = 2,
    val breathContinuousMode: Boolean = false,
    val breathPhase: BreathPhase = BreathPhase.IDLE,
    val breathPhaseBeat: Int = 0,
    val breathPhaseTotalBeats: Int = 4,
    val breathPhaseProgress: Float = 0f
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

    private val bluetoothAudioController = BluetoothAudioController(
        context = appContext,
        onNoisyDisconnect = {
            viewModelScope.launch {
                if (_uiState.value.isPlaying) {
                    halt("Corneta Bluetooth desconectada · Audio pausado.", hard = true)
                }
            }
        },
        onAudioFocusLoss = { transient ->
            viewModelScope.launch {
                if (_uiState.value.isPlaying) {
                    halt(
                        if (transient) "Audio interrumpido temporalmente." else "Otro audio tomó el foco · Pausado.",
                        hard = true
                    )
                }
            }
        },
        onBluetoothRouteChanged = { connected ->
            _uiState.update { it.copy(bluetoothOutputDetected = connected) }
            val st = _uiState.value
            synth.setBluetoothSpeakerMode(st.bluetoothSpeakerMode || connected)
        }
    )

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
    private val tunerNoteWindow = ArrayDeque<Float>(8)
    private val tunerCurrentNoteSamples = mutableListOf<Float>()
    private val tunerPhraseSamples = mutableListOf<Float>()
    private val tunerTimeWindow = ArrayDeque<Pair<Long, Float?>>(120)
    private var tunerLastMidi: Double? = null

    private val tapTimestamps = ArrayDeque<Long>(6)
    private var sessionStartMs: Long = 0L
    private var sessionAccuracySum: Int = 0
    private var sessionAccuracyCount: Int = 0
    private var welcomeChimeHandled = false

    private val _notificationPermissionRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 2)
    val notificationPermissionRequests: SharedFlow<Unit> = _notificationPermissionRequests.asSharedFlow()

    companion object {
        const val WELCOME_COOLDOWN_MS = 4L * 60L * 60L * 1000L
        const val CURRENT_WELCOME_INTRO_REV = 2
    }

    init {
        bluetoothAudioController.register()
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
                    directorFocus = saved.directorFocus,
                    soloVoiceIndex = if (saved.satbEnabled.count { it } == 1) saved.satbEnabled.indexOfFirst { it } else null,
                    welcomeChimeEnabled = saved.welcomeChimeEnabled,
                    lastWelcomeChimeMs = saved.lastWelcomeChimeMs,
                    wideStereoChoirEnabled = saved.wideStereoChoir,
                    portamentoEnabled = saved.portamentoEnabled,
                    breathPulseAudioEnabled = saved.breathPulseEnabled,
                    settingsLoaded = true,
                    introIsCinematic = (System.currentTimeMillis() - saved.lastWelcomeChimeMs) >= WELCOME_COOLDOWN_MS || saved.welcomeIntroRev < CURRENT_WELCOME_INTRO_REV,
                    backgroundPlaybackEnabled = saved.backgroundPlaybackEnabled,
                    showPiano = saved.showPiano,
                    showSatb = saved.showSatb,
                    showControls = saved.showControls,
                    pedagogyOpen = saved.pedagogyOpen,
                    satbEnabled = saved.satbEnabled,
                    voices = hydratedVoices,
                    showOnboarding = !saved.onboardingCompleted,
                    bluetoothSpeakerMode = saved.bluetoothSpeakerMode,
                    monoSpeakerOutput = saved.monoSpeakerOutput,
                    bluetoothLatencyMs = saved.bluetoothLatencyMs,
                    directorStepPauseEnabled = saved.directorStepPauseEnabled,
                    breathInhaleBeats = saved.breathInhaleBeats,
                    breathHoldBeats = saved.breathHoldBeats,
                    breathExhaleBeats = saved.breathExhaleBeats,
                    breathRestBeats = saved.breathRestBeats,
                    breathContinuousMode = saved.breathContinuousMode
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
            synth.setWideStereoChoir(saved.wideStereoChoir)
            synth.setMonoSpeakerMode(saved.monoSpeakerOutput)
            synth.setBluetoothSpeakerMode(saved.bluetoothSpeakerMode || _uiState.value.bluetoothOutputDetected)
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
        bluetoothAudioController.unregister()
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
                    directorFocus = s.directorFocus,
                    welcomeChimeEnabled = s.welcomeChimeEnabled,
                    lastWelcomeChimeMs = s.lastWelcomeChimeMs,
                    wideStereoChoir = s.wideStereoChoirEnabled,
                    portamentoEnabled = s.portamentoEnabled,
                    breathPulseEnabled = s.breathPulseAudioEnabled,
                    backgroundPlaybackEnabled = s.backgroundPlaybackEnabled,
                    showPiano = s.showPiano,
                    showSatb = s.showSatb,
                    showControls = s.showControls,
                    pedagogyOpen = s.pedagogyOpen,
                    satbEnabled = s.satbEnabled,
                    voiceLowBounds = s.voices.map { it.loFull },
                    voiceHighBounds = s.voices.map { it.hiFull },
                    customSoundFontName = s.customSoundFontName,
                    onboardingCompleted = onboardingCompleted,
                    bluetoothSpeakerMode = s.bluetoothSpeakerMode,
                    monoSpeakerOutput = s.monoSpeakerOutput,
                    bluetoothLatencyMs = s.bluetoothLatencyMs,
                    directorStepPauseEnabled = s.directorStepPauseEnabled,
                    breathInhaleBeats = s.breathInhaleBeats,
                    breathHoldBeats = s.breathHoldBeats,
                    breathExhaleBeats = s.breathExhaleBeats,
                    breathRestBeats = s.breathRestBeats,
                    breathContinuousMode = s.breathContinuousMode
                )
            )
        }
    }

    fun maybeTriggerWelcomeChime(isRingerNormal: Boolean) {
        if (welcomeChimeHandled) return
        val s = _uiState.value
        if (!s.settingsLoaded) return
        welcomeChimeHandled = true
        if (!s.introIsCinematic) return
        val now = System.currentTimeMillis()
        _uiState.update { it.copy(lastWelcomeChimeMs = now) }
        viewModelScope.launch {
            prefsRepo.recordWelcomeChimePlayed(now, CURRENT_WELCOME_INTRO_REV)
        }
        if (s.welcomeChimeEnabled && isRingerNormal && !s.isPlaying) {
            synth.playWelcomeChime(s.a4Hz)
        }
    }

    fun replayWelcomeIntro(isRingerNormal: Boolean) {
        triggerHaptic(10)
        val s = _uiState.value
        _uiState.update { it.copy(introIsCinematic = true, replayIntroTrigger = it.replayIntroTrigger + 1) }
        if (s.welcomeChimeEnabled && isRingerNormal && !s.isPlaying) {
            synth.playWelcomeChime(s.a4Hz)
        }
    }

    fun setWelcomeChimeEnabled(enabled: Boolean) {
        triggerHaptic(8)
        _uiState.update { it.copy(welcomeChimeEnabled = enabled) }
        persist()
    }

    fun setWideStereoChoirEnabled(enabled: Boolean) {
        triggerHaptic(8)
        synth.setWideStereoChoir(enabled)
        _uiState.update { it.copy(wideStereoChoirEnabled = enabled) }
        persist()
    }

    fun setPortamentoEnabled(enabled: Boolean) {
        triggerHaptic(8)
        _uiState.update { it.copy(portamentoEnabled = enabled) }
        persist()
    }

    fun setBreathPulseAudioEnabled(enabled: Boolean) {
        triggerHaptic(8)
        _uiState.update { it.copy(breathPulseAudioEnabled = enabled) }
        persist()
    }

    fun setBluetoothSpeakerMode(enabled: Boolean) {
        triggerHaptic(10)
        _uiState.update { it.copy(bluetoothSpeakerMode = enabled) }
        synth.setBluetoothSpeakerMode(enabled || _uiState.value.bluetoothOutputDetected)
        persist()
        emitToast(
            if (enabled) "Modo Corneta Bluetooth activo · Proyección y pre-pulso listos."
            else "Modo Corneta Bluetooth desactivado."
        )
    }

    fun setMonoSpeakerOutput(enabled: Boolean) {
        triggerHaptic(8)
        synth.setMonoSpeakerMode(enabled)
        _uiState.update { it.copy(monoSpeakerOutput = enabled) }
        persist()
    }

    fun setBluetoothLatencyMs(ms: Int) {
        _uiState.update { it.copy(bluetoothLatencyMs = ms.coerceIn(0, 450)) }
        persist()
    }

    fun setDirectorStepPauseEnabled(enabled: Boolean) {
        triggerHaptic(8)
        _uiState.update {
            it.copy(
                directorStepPauseEnabled = enabled,
                routineWaitingForDirector = if (!enabled) false else it.routineWaitingForDirector
            )
        }
        persist()
        emitToast(
            if (enabled) "Pausa para explicar entre fases activada."
            else "Transición automática continua entre fases."
        )
    }

    private fun maybeRestartBreathPlayback() {
        val s = _uiState.value
        if (s.isPlaying && s.currentExercise.id == "breath_flow") {
            launchCurrentPattern()
        }
    }

    fun setBreathInhaleBeats(beats: Int) {
        triggerHaptic(6)
        _uiState.update { it.copy(breathInhaleBeats = beats.coerceIn(2, 8)) }
        persist()
        maybeRestartBreathPlayback()
    }

    fun setBreathHoldBeats(beats: Int) {
        triggerHaptic(6)
        _uiState.update { it.copy(breathHoldBeats = beats.coerceIn(0, 8)) }
        persist()
        maybeRestartBreathPlayback()
    }

    fun setBreathExhaleBeats(beats: Int) {
        triggerHaptic(6)
        _uiState.update { it.copy(breathExhaleBeats = beats.coerceIn(4, 16)) }
        persist()
        maybeRestartBreathPlayback()
    }

    fun setBreathRestBeats(beats: Int) {
        triggerHaptic(6)
        _uiState.update { it.copy(breathRestBeats = beats.coerceIn(1, 4)) }
        persist()
        maybeRestartBreathPlayback()
    }

    fun setBreathContinuousMode(enabled: Boolean) {
        triggerHaptic(8)
        _uiState.update { it.copy(breathContinuousMode = enabled) }
        persist()
        maybeRestartBreathPlayback()
    }

    fun applyBreathPreset(inhale: Int, hold: Int, exhale: Int, rest: Int = 2) {
        triggerHaptic(10)
        _uiState.update {
            it.copy(
                breathInhaleBeats = inhale.coerceIn(2, 8),
                breathHoldBeats = hold.coerceIn(0, 8),
                breathExhaleBeats = exhale.coerceIn(4, 16),
                breathRestBeats = rest.coerceIn(1, 4)
            )
        }
        persist()
        maybeRestartBreathPlayback()
    }

    fun consumeCelebration() {
        _uiState.update { it.copy(celebrationMessage = null) }
    }

    private fun triggerCelebration(message: String) {
        _uiState.update { it.copy(celebrationTrigger = it.celebrationTrigger + 1, celebrationMessage = message) }
    }

    private fun toneFreq(midi: Int, tonalRootMidi: Int, s: VocalCorUiState): Double {
        return NoteHelper.frequencyHzDouble(midi, s.a4Hz, s.tuningSystem, tonalRootMidi)
    }

    private fun btPreRollSec(s: VocalCorUiState, defaultSec: Float = 0.02f): Float {
        val btActive = s.bluetoothSpeakerMode || s.bluetoothOutputDetected
        return if (btActive) {
            synth.triggerBluetoothWarmup(0.22f)
            0.24f
        } else {
            defaultSec
        }
    }

    // --- Domain Helpers ---
    fun fits(v: VoicePart, root: Int, s: VocalCorUiState = _uiState.value): Boolean =
        ChoralMethodology.fitsVoicePart(v, root, s.currentExercise, s.bridgeEnabled)

    fun zoneOf(v: VoicePart, root: Int, s: VocalCorUiState = _uiState.value): VoiceZoneStatus =
        ChoralMethodology.zoneOfVoicePart(v, root, s.currentExercise, s.bridgeEnabled)

    fun anyFit(root: Int, s: VocalCorUiState = _uiState.value): Boolean =
        ChoralMethodology.anyVoiceFits(
            rootMidi = root,
            voices = s.voices,
            satbEnabled = s.satbEnabled,
            isDirectorView = s.isDirectorView,
            role = s.role,
            guideMode = s.guideMode,
            exercise = s.currentExercise,
            bridgeEnabled = s.bridgeEnabled
        )

    fun activeShift(s: VocalCorUiState = _uiState.value, root: Int = s.rootMidi): Int {
        if (s.isDirectorView) {
            val soloIdx = s.soloVoiceIndex
            if (soloIdx != null && s.satbEnabled[soloIdx]) {
                return s.voices[soloIdx].shift
            }
            val men = (s.satbEnabled[0] && fits(s.voices[0], root, s)) ||
                (s.satbEnabled[1] && fits(s.voices[1], root, s))
            val wom = (s.satbEnabled[2] && fits(s.voices[2], root, s)) ||
                (s.satbEnabled[3] && fits(s.voices[3], root, s))
            if (s.directorFocus == DirectorFocus.WOMEN_ONLY || (!men && wom)) return 12
            if (s.directorFocus == DirectorFocus.MEN_ONLY || (men && !wom)) return 0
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

    private fun comfortRootFor(s: VocalCorUiState): Int =
        ChoralMethodology.comfortRootFor(
            voices = s.voices,
            satbEnabled = s.satbEnabled,
            isDirectorView = s.isDirectorView,
            role = s.role,
            guideMode = s.guideMode,
            exercise = s.currentExercise,
            sweepDirection = s.sweepDirection,
            bridgeEnabled = s.bridgeEnabled
        )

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
        val preDelay = btPreRollSec(s, 0.02f)
        synth.playScheduledTone(
            midi = sampleMidi,
            delaySec = preDelay,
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
                    next = next.copy(showSatb = true, showPiano = false, showControls = false, satbEnabled = listOf(true, true, true, true), directorStepPauseEnabled = true)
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
        _uiState.update { it.copy(a4Hz = a4.coerceIn(415, 446)) }
        persist()
        if (!_uiState.value.isPlaying && !_uiState.value.currentExercise.isGuidedOnly) playOnce()
    }

    fun setTunerToleranceCents(cents: Int) {
        _uiState.update { it.copy(tunerToleranceCents = cents.coerceIn(10, 50)) }
    }

    fun setTunerShowAfterPhrase(enabled: Boolean) {
        _uiState.update {
            it.copy(
                tunerShowAfterPhrase = enabled,
                tunerDelayedSummaryText = if (!enabled) null else it.tunerDelayedSummaryText
            )
        }
    }

    fun setSovtDurationSec(sec: Int) {
        _uiState.update { it.copy(sovtDurationSec = sec.coerceIn(60, 90)) }
    }

    fun setShowEvidenceLevel(enabled: Boolean) {
        _uiState.update { it.copy(showEvidenceLevel = enabled) }
    }

    fun setVowelIpaPreference(pref: VowelIpaPreference) {
        _uiState.update { it.copy(vowelIpaPreference = pref) }
    }

    fun setVowelModificationEnabled(enabled: Boolean) {
        _uiState.update { it.copy(vowelModificationEnabled = enabled) }
    }

    fun adjustPassaggioZone(voiceIndex: Int, isSecond: Boolean, deltaSemitones: Int) {
        _uiState.update { s ->
            val updated = s.passaggioZones.toMutableList()
            val cur = updated.getOrNull(voiceIndex) ?: return@update s
            updated[voiceIndex] = if (isSecond) {
                val nextSecond = (cur.secondPassaggioMidi + deltaSemitones).coerceIn(cur.firstPassaggioMidi + 2, 83)
                cur.copy(secondPassaggioMidi = nextSecond)
            } else {
                val nextFirst = (cur.firstPassaggioMidi + deltaSemitones).coerceIn(48, cur.secondPassaggioMidi - 2)
                cur.copy(firstPassaggioMidi = nextFirst)
            }
            s.copy(passaggioZones = updated)
        }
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

    fun setDirectorFocus(focus: DirectorFocus) {
        triggerHaptic(10)
        _uiState.update { s ->
            val newMask = when (focus) {
                DirectorFocus.WOMEN_ONLY -> listOf(false, false, true, true)
                DirectorFocus.MEN_ONLY -> listOf(true, true, false, false)
                DirectorFocus.ALL, DirectorFocus.CHORD -> listOf(true, true, true, true)
            }
            val newGuide = when (focus) {
                DirectorFocus.WOMEN_ONLY -> GuideVoiceMode.WOMEN
                DirectorFocus.MEN_ONLY -> GuideVoiceMode.MEN
                DirectorFocus.ALL, DirectorFocus.CHORD -> GuideVoiceMode.BOTH
            }
            var next = s.copy(
                directorFocus = focus,
                soloVoiceIndex = null,
                satbEnabled = newMask,
                guideMode = newGuide,
                satbChordMode = (focus == DirectorFocus.CHORD)
            )
            if (!anyFit(next.rootMidi, next)) {
                next = next.copy(rootMidi = comfortRootFor(next))
            }
            val act = next.voices.indices.map { i -> next.satbEnabled[i] && fits(next.voices[i], next.rootMidi, next) }
            val (aTxt, aLvl) = computeAlert(next, next.rootMidi, act, act, false)
            next.copy(
                tunerTargetMidi = next.rootMidi + activeShift(next, next.rootMidi),
                dirAlertText = aTxt,
                dirAlertLevel = aLvl
            ).withRangeBounds()
        }
        emitToast(
            when (focus) {
                DirectorFocus.WOMEN_ONLY -> "Referencia agudas: Contraltos y Sopranos (octava aguda)"
                DirectorFocus.MEN_ONLY -> "Referencia graves: Bajos y Tenores (octava grave)"
                DirectorFocus.ALL -> "Todas las cuerdas SATB activas"
                DirectorFocus.CHORD -> "Acorde SATB a 4 voces activo"
            }
        )
        persist()
    }

    fun selectDirectorSection(voiceIndex: Int) {
        val currentSolo = _uiState.value.soloVoiceIndex
        if (currentSolo == voiceIndex) {
            setDirectorFocus(DirectorFocus.ALL)
            return
        }
        triggerHaptic(12)
        val v = _uiState.value.voices[voiceIndex]
        _uiState.update { s ->
            val isWomen = voiceIndex >= 2
            var next = s.copy(
                soloVoiceIndex = voiceIndex,
                satbEnabled = List(4) { it == voiceIndex },
                guideMode = if (isWomen) GuideVoiceMode.WOMEN else GuideVoiceMode.MEN,
                directorFocus = if (isWomen) DirectorFocus.WOMEN_ONLY else DirectorFocus.MEN_ONLY,
                satbChordMode = false
            )
            if (!anyFit(next.rootMidi, next) || s.voices[voiceIndex].let { !fits(it, next.rootMidi, next) }) {
                next = next.copy(rootMidi = comfortRootFor(next))
            }
            val act = next.voices.indices.map { i -> next.satbEnabled[i] && fits(next.voices[i], next.rootMidi, next) }
            val (aTxt, aLvl) = computeAlert(next, next.rootMidi, act, act, false)
            next.copy(
                tunerTargetMidi = next.rootMidi + v.shift,
                dirAlertText = aTxt,
                dirAlertLevel = aLvl
            ).withRangeBounds()
        }
        emitToast("Solo ${v.fullName} (octava ${if (voiceIndex >= 2) "aguda" else "grave"})")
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
            val singleIdx = if (updated.count { it } == 1) updated.indexOfFirst { it } else null
            val hasMen = updated[0] || updated[1]
            val hasWom = updated[2] || updated[3]
            val focus = when {
                hasWom && !hasMen -> DirectorFocus.WOMEN_ONLY
                hasMen && !hasWom -> DirectorFocus.MEN_ONLY
                s.satbChordMode -> DirectorFocus.CHORD
                else -> DirectorFocus.ALL
            }
            val guide = when {
                hasWom && !hasMen -> GuideVoiceMode.WOMEN
                hasMen && !hasWom -> GuideVoiceMode.MEN
                else -> GuideVoiceMode.BOTH
            }
            var next = s.copy(
                satbEnabled = updated,
                soloVoiceIndex = singleIdx,
                directorFocus = focus,
                guideMode = guide
            )
            if (!anyFit(next.rootMidi, next)) next = next.copy(rootMidi = comfortRootFor(next))
            val act = next.voices.indices.map { i -> next.satbEnabled[i] && fits(next.voices[i], next.rootMidi, next) }
            val (aTxt, aLvl) = computeAlert(next, next.rootMidi, act, act, false)
            next.copy(
                tunerTargetMidi = next.rootMidi + activeShift(next, next.rootMidi),
                dirAlertText = aTxt,
                dirAlertLevel = aLvl
            ).withRangeBounds()
        }
        persist()
    }

    fun soloSatbVoice(voiceIndex: Int) {
        selectDirectorSection(voiceIndex)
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
                routineWaitingForDirector = false,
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
        _uiState.update { s ->
            var next = s.copy(guideMode = mode)
            if (!next.isDirectorView && !anyFit(next.rootMidi, next)) {
                next = next.copy(rootMidi = comfortRootFor(next))
            }
            val act = next.voices.indices.map { i -> next.satbEnabled[i] && fits(next.voices[i], next.rootMidi, next) }
            val (aTxt, aLvl) = computeAlert(next, next.rootMidi, act, act, false)
            next.copy(
                tunerTargetMidi = next.rootMidi + activeShift(next, next.rootMidi),
                dirAlertText = aTxt,
                dirAlertLevel = aLvl
            ).withRangeBounds()
        }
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
        var prev: Int? = null
        return s.voices.indices.map { idx ->
            val v = s.voices[idx]
            var n = root + s.chordPadQuality.intervals[idx]
            val lo = v.effectiveLo(s.bridgeEnabled)
            val hi = v.effectiveHi(s.bridgeEnabled)
            while (n < lo && n + 12 <= hi) n += 12
            while (n > hi && n - 12 >= lo) n -= 12
            if (prev != null) {
                while (n < prev!! && n + 12 <= hi) n += 12
            }
            val finalNote = n.coerceIn(NoteHelper.MIN_MIDI, NoteHelper.MAX_MIDI)
            prev = finalNote
            finalNote
        }
    }

    fun playChordPad() {
        triggerHaptic(10)
        val s = _uiState.value
        val notes = chordPadNotes(s)
        val pans = floatArrayOf(-0.48f, -0.16f, 0.16f, 0.48f)
        val vol = 0.14f
        synth.ensureStarted()
        val preDelay = btPreRollSec(s, 0.02f)
        notes.forEachIndexed { idx, midi ->
            synth.playScheduledTone(
                midi = midi,
                delaySec = preDelay + idx * 0.03f,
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
        val preDelay = btPreRollSec(s, 0.02f)
        synth.playScheduledTone(
            midi = midi,
            delaySec = preDelay,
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
        sequenceJob?.cancel()
        animJob?.cancel()
        synth.stopSequenceTones()
        val pauseFirst = _uiState.value.directorStepPauseEnabled
        if (!pauseFirst) {
            beginSessionTracking()
        }
        _uiState.update { s ->
            val first = routine.steps.first()
            val prepared = applyRoutineStepToState(
                s.copy(
                    previewRoutine = null,
                    activeRoutine = routine,
                    routineStepIndex = 0,
                    routineStepRepeatCount = 0,
                    activeTab = AppTab.STUDIO,
                    isPlaying = !pauseFirst,
                    routineWaitingForDirector = pauseFirst
                ),
                first,
                null
            )
            val act = prepared.voices.indices.map { i -> prepared.satbEnabled[i] && fits(prepared.voices[i], prepared.rootMidi, prepared) }
            val (aTxt, aLvl) = computeAlert(prepared, prepared.rootMidi, act, act, false)
            prepared.copy(
                dirAlertText = aTxt,
                dirAlertLevel = aLvl,
                cueText = if (pauseFirst) "Explica la fase 1 al coro" else prepared.cueText,
                cuePhase = CuePhase.IDLE,
                studioSoundLevel = 0f
            )
        }
        if (!pauseFirst) {
            updateForegroundServiceNotification()
            launchCurrentPattern()
        } else {
            PlaybackForegroundService.stop(appContext)
        }
    }

    fun continueRoutineAfterBriefing() {
        val s = _uiState.value
        val routine = s.activeRoutine ?: return
        triggerHaptic(12)
        runToken++
        sequenceJob?.cancel()
        animJob?.cancel()
        synth.stopSequenceTones()
        beginSessionTracking()
        _uiState.update {
            it.copy(
                routineWaitingForDirector = false,
                isPlaying = true
            )
        }
        updateForegroundServiceNotification()
        launchCurrentPattern(seamlessFromPrevious = false)
    }

    fun playRoutineBriefingDemo() {
        val s = _uiState.value
        if (s.activeRoutine == null) return
        triggerHaptic(10)
        sequenceJob?.cancel()
        animJob?.cancel()
        synth.stopSequenceTones()
        _uiState.update { it.copy(isPlaying = false, routineWaitingForDirector = true) }
        launchCurrentPattern(seamlessFromPrevious = false)
    }

    fun skipRoutineBriefingStep() {
        nextRoutineStep()
    }

    fun nextRoutineStep() {
        val s = _uiState.value
        val routine = s.activeRoutine ?: return
        val nextIdx = s.routineStepIndex + 1
        if (nextIdx >= routine.steps.size) {
            stopRoutine()
            playResolvedFinalChord(_uiState.value)
            triggerCelebration("Rutina completada · ${routine.name}")
            halt("Rutina «${routine.name}» completada.", hard = false)
            return
        }
        sequenceJob?.cancel()
        animJob?.cancel()
        synth.stopSequenceTones()
        val pauseNext = s.directorStepPauseEnabled
        val step = routine.steps[nextIdx]
        val prevRoot = s.rootMidi
        val nextEx = ChoralCatalog.exercises[step.exerciseIndex]
        _uiState.update { curr ->
            val updated = applyRoutineStepToState(
                curr.copy(
                    routineStepIndex = nextIdx,
                    routineStepRepeatCount = 0,
                    routineWaitingForDirector = pauseNext,
                    isPlaying = !pauseNext && curr.isPlaying
                ),
                step,
                prevRoot
            )
            val act = updated.voices.indices.map { i -> updated.satbEnabled[i] && fits(updated.voices[i], updated.rootMidi, updated) }
            val (aTxt, aLvl) = computeAlert(updated, updated.rootMidi, act, act, false)
            updated.copy(
                dirAlertText = aTxt,
                dirAlertLevel = aLvl,
                cueText = if (pauseNext) "Pausa · Explica: ${nextEx.name}" else updated.cueText,
                cuePhase = CuePhase.IDLE,
                studioSoundLevel = 0f
            )
        }
        if (pauseNext) {
            PlaybackForegroundService.stop(appContext)
            emitToast("Fase ${nextIdx + 1}: ${nextEx.name} lista para explicar")
        } else {
            if (s.manualJumpAlert && prevRoot != _uiState.value.rootMidi) {
                previousRootForTransition = prevRoot
            }
            launchCurrentPattern(seamlessFromPrevious = !nextEx.isGuidedOnly)
        }
    }

    fun stopRoutine() {
        _uiState.update {
            it.copy(
                activeRoutine = null,
                routineStepIndex = 0,
                routineStepRepeatCount = 0,
                routineWaitingForDirector = false
            )
        }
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

    private fun satbChordNotes(s: VocalCorUiState, root: Int, minorThird: Boolean = false): List<Int> =
        ChoralMethodology.satbChordNotes(
            voices = s.voices,
            satbEnabled = s.satbEnabled,
            rootMidi = root,
            bridgeEnabled = s.bridgeEnabled,
            minorThird = minorThird
        )

    fun satbDisplayMidi(s: VocalCorUiState, voiceIndex: Int): Int {
        val v = s.voices[voiceIndex]
        if (s.isDirectorView && (s.directorFocus == DirectorFocus.CHORD || s.satbChordMode)) {
            val intervals = listOf(0, 7, 12, 16)
            var prev: Int? = null
            var result = s.rootMidi + v.shift
            for (idx in 0..voiceIndex) {
                val vi = s.voices[idx]
                var n = s.rootMidi + intervals[idx]
                val lo = vi.effectiveLo(s.bridgeEnabled)
                val hi = vi.effectiveHi(s.bridgeEnabled)
                while (n < lo && n + 12 <= hi) n += 12
                while (n > hi && n - 12 >= lo) n -= 12
                if (prev != null) {
                    while (n < prev!! && n + 12 <= hi) n += 12
                }
                val clamped = n.coerceIn(NoteHelper.MIN_MIDI, NoteHelper.MAX_MIDI)
                prev = clamped
                if (idx == voiceIndex) result = clamped
            }
            return result
        }
        return s.rootMidi + v.shift + (s.currentExercise.events.firstOrNull()?.notes?.firstOrNull() ?: 0)
    }

    private fun playResolvedFinalChord(s: VocalCorUiState) {
        synth.ensureStarted()
        val preDelay = btPreRollSec(s, 0.04f)
        val shift = activeShift(s, s.rootMidi)
        val base = s.rootMidi + shift
        val chord = if (s.isDirectorView && (s.satbChordMode || s.directorFocus == DirectorFocus.ALL)) {
            satbChordNotes(s, s.rootMidi).ifEmpty { listOf(base, base + 7, base + 12) }
        } else {
            listOf(base, base + 7, base + 12)
        }
        val pans = listOf(-0.42f, -0.12f, 0.12f, 0.42f)
        val perVol = (0.16f / kotlin.math.sqrt(chord.size.toFloat().coerceAtLeast(1f))).coerceIn(0.05f, 0.14f)
        chord.forEachIndexed { idx, midi ->
            synth.playScheduledTone(
                midi = midi,
                delaySec = preDelay + idx * 0.05f,
                durationSec = 1.65f,
                volume = perVol,
                a4Hz = s.a4Hz,
                timbre = s.timbre,
                isPad = idx == 0,
                syllable = "OO",
                stereoPan = pans.getOrElse(idx) { 0f },
                freqHzOverride = toneFreq(midi, s.rootMidi, s),
                releaseSec = 1.35f
            )
        }
    }

    private fun restoreIdleCueText(state: VocalCorUiState): String = when {
        state.routineWaitingForDirector && state.activeRoutine != null ->
            "Explica la fase ${state.routineStepIndex + 1} al coro"
        state.currentExercise.isGuidedOnly -> "Guía sin tono musical"
        else -> "Toca para empezar"
    }

    fun giveReferenceNote(customMidi: Int? = null): Long {
        val s = _uiState.value
        val wasPlaying = s.isPlaying && customMidi == null
        val soloIdx = s.soloVoiceIndex
        val m = customMidi ?: (s.rootMidi + activeShift(s))
        sequenceJob?.cancel()
        cancelSequence()
        _uiState.update { it.copy(isPlaying = wasPlaying) }
        synth.ensureStarted()
        val preDelay = btPreRollSec(s, 0.06f)
        val preMs = (preDelay * 1000f).toLong()

        val token = ++runToken
        val isSatbChord = customMidi == null && s.isDirectorView && s.satbChordMode && soloIdx == null
        val isBoth = customMidi == null && !isSatbChord && s.isDirectorView && soloIdx == null &&
            s.directorFocus == DirectorFocus.ALL && s.guideMode == GuideVoiceMode.BOTH
        val durationMs: Long

        if (isSatbChord) {
            val chordNotes = satbChordNotes(s, s.rootMidi).ifEmpty { listOf(m) }
            val pans = listOf(-0.48f, -0.16f, 0.16f, 0.48f)
            val perVol = (0.24f / kotlin.math.sqrt(chordNotes.size.toFloat())).coerceIn(0.08f, 0.22f)
            chordNotes.forEachIndexed { idx, note ->
                val delay = preDelay + idx * 0.09f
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
                    freqHzOverride = toneFreq(note, s.rootMidi, s),
                    releaseSec = 0.70f
                )
            }
            durationMs = preMs + 1840L
            sequenceJob = viewModelScope.launch {
                delay(preMs)
                if (token != runToken) return@launch
                _uiState.update { it.copy(litNotes = chordNotes.toSet(), cueText = "Acorde SATB", cuePhase = CuePhase.SING, studioSoundLevel = 0.72f) }
                delay(1840)
                if (token != runToken) return@launch
                if (wasPlaying && _uiState.value.isPlaying) {
                    launchCurrentPattern(seamlessFromPrevious = true)
                } else {
                    _uiState.update { it.copy(litNotes = emptySet(), cueText = restoreIdleCueText(it), cuePhase = CuePhase.IDLE, studioSoundLevel = 0f) }
                }
            }
        } else if (isBoth) {
            synth.playScheduledTone(s.rootMidi, preDelay, 1.4f, 0.24f, s.a4Hz, s.timbre, isPad = false, syllable = "AA", stereoPan = -0.22f, freqHzOverride = toneFreq(s.rootMidi, s.rootMidi, s), releaseSec = 0.55f)
            synth.playScheduledTone(s.rootMidi + 12, preDelay + 1.60f, 1.4f, 0.24f, s.a4Hz, s.timbre, isPad = false, syllable = "AA", stereoPan = 0.22f, freqHzOverride = toneFreq(s.rootMidi + 12, s.rootMidi, s), releaseSec = 0.65f)
            durationMs = preMs + 3220L
            sequenceJob = viewModelScope.launch {
                delay(preMs)
                if (token != runToken) return@launch
                _uiState.update { it.copy(litNotes = setOf(s.rootMidi), cueText = "Nota graves", cuePhase = CuePhase.SING, studioSoundLevel = 0.68f) }
                delay(1600)
                if (token != runToken) return@launch
                _uiState.update { it.copy(litNotes = setOf(s.rootMidi + 12), cueText = "Nota agudas", cuePhase = CuePhase.SING, studioSoundLevel = 0.75f) }
                delay(1620)
                if (token != runToken) return@launch
                if (wasPlaying && _uiState.value.isPlaying) {
                    launchCurrentPattern(seamlessFromPrevious = true)
                } else {
                    _uiState.update { it.copy(litNotes = emptySet(), cueText = restoreIdleCueText(it), cuePhase = CuePhase.IDLE, studioSoundLevel = 0f) }
                }
            }
        } else {
            val sectionPan = when (soloIdx) {
                0 -> -0.42f
                1 -> -0.15f
                2 -> 0.15f
                3 -> 0.42f
                else -> if (s.isDirectorView && s.directorFocus == DirectorFocus.WOMEN_ONLY) 0.22f else 0f
            }
            val cueLbl = if (customMidi == null && s.isDirectorView && soloIdx != null) {
                "Ref. ${s.voices[soloIdx].shortName} · ${NoteHelper.noteName(m, s.noteNotation)}"
            } else if (customMidi == null && s.isDirectorView && s.directorFocus == DirectorFocus.WOMEN_ONLY) {
                "Ref. Agudas · ${NoteHelper.noteName(m, s.noteNotation)}"
            } else if (customMidi == null && s.isDirectorView && s.directorFocus == DirectorFocus.MEN_ONLY) {
                "Ref. Graves · ${NoteHelper.noteName(m, s.noteNotation)}"
            } else {
                "Tono ${NoteHelper.noteName(m, s.noteNotation)}"
            }
            synth.playScheduledTone(m, preDelay, 1.6f, 0.24f, s.a4Hz, s.timbre, isPad = false, syllable = "AA", stereoPan = sectionPan, freqHzOverride = toneFreq(m, m, s), releaseSec = 0.70f)
            durationMs = preMs + 1670L
            sequenceJob = viewModelScope.launch {
                delay(preMs)
                if (token != runToken) return@launch
                _uiState.update { it.copy(litNotes = setOf(m), cueText = cueLbl, cuePhase = CuePhase.SING, studioSoundLevel = 0.70f) }
                delay(1670)
                if (token != runToken) return@launch
                if (wasPlaying && _uiState.value.isPlaying) {
                    launchCurrentPattern(seamlessFromPrevious = true)
                } else {
                    _uiState.update { it.copy(litNotes = emptySet(), cueText = restoreIdleCueText(it), cuePhase = CuePhase.IDLE, studioSoundLevel = 0f) }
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
            launchCurrentPattern(seamlessFromPrevious = true)
        } else {
            playOnce()
        }
    }

    private fun halt(message: String, hard: Boolean) {
        runToken++
        sequenceJob?.cancel()
        if (hard) {
            cancelSequence()
        } else {
            animJob?.cancel()
            coachListeningActive = false
            pitchDetector.setPhraseCaptureEnabled(false)
            _uiState.update {
                it.copy(
                    litNotes = emptySet(),
                    cueText = if (it.currentExercise.isGuidedOnly) "Guía sin tono musical" else "Toca para empezar",
                    cuePhase = CuePhase.IDLE,
                    beatDotsActive = -1,
                    melodyAnimActive = false,
                    melodyCurrentBeat = -1f,
                    melodyInSing = false,
                    melodyPrepProgress = 0f,
                    studioSoundLevel = 0f
                )
            }
        }
        PlaybackForegroundService.stop(appContext)
        bluetoothAudioController.abandonFocus()
        finalizeSessionTrackingIfAny()
        _uiState.update { it.copy(isPlaying = false, breathPhase = BreathPhase.IDLE, breathPhaseBeat = 0, breathPhaseProgress = 0f) }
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
                cueText = if (it.currentExercise.isGuidedOnly) "Guía sin tono musical" else "Toca para empezar",
                cuePhase = CuePhase.IDLE,
                beatDotsActive = -1,
                melodyAnimActive = false,
                melodyCurrentBeat = -1f,
                melodyInSing = false,
                melodyPrepProgress = 0f,
                studioSoundLevel = 0f,
                guidedTimerRemainingSec = 0,
                guidedTimerTotalSec = 0,
                breathPhase = BreathPhase.IDLE,
                breathPhaseBeat = 0,
                breathPhaseProgress = 0f
            )
        }
    }

    private fun launchCurrentPattern(seamlessFromPrevious: Boolean = false) {
        sequenceJob?.cancel()
        val s = _uiState.value
        val ex = s.currentExercise

        if (seamlessFromPrevious && !ex.isGuidedOnly) {
            animJob?.cancel()
            synth.cancelFutureSequenceTones()
            coachListeningActive = false
            pitchDetector.setPhraseCaptureEnabled(false)
        } else {
            cancelSequence()
        }

        val btActive = s.bluetoothSpeakerMode || s.bluetoothOutputDetected
        val btVisLatencyMs = if (btActive) s.bluetoothLatencyMs.toLong() else 0L

        // Fases 1 y 2: Cuerpo (en silencio con foco progresivo) y Respiración (ciclo respiratorio /s/-/sh/ personalizable)
        if (ex.isGuidedOnly) {
            bluetoothAudioController.requestFocus()
            synth.ensureStarted()
            updateForegroundServiceNotification()
            val token = ++runToken
            val routine = s.activeRoutine
            val stepOverride = routine?.steps?.getOrNull(s.routineStepIndex)?.durationSecOverride

            if (ex.id == "body_align") {
                val isPreview = !_uiState.value.isPlaying && s.routineWaitingForDirector
                val totalSec = if (isPreview) 6 else (stepOverride ?: ex.defaultGuidedSeconds).coerceIn(15, 120)
                val postureCues = listOf(
                    "Pies al ancho de hombros · Rodillas sueltas",
                    "Pecho amplio y libre · Hombros descansados",
                    "Nuca larga y mandíbula suave · Respira hondo"
                )
                _uiState.update {
                    it.copy(
                        guidedTimerTotalSec = totalSec,
                        guidedTimerRemainingSec = totalSec,
                        cuePhase = CuePhase.BREATH,
                        breathPhase = BreathPhase.IDLE,
                        breathPhaseBeat = 0,
                        breathPhaseTotalBeats = 3,
                        breathPhaseProgress = 0f,
                        cueText = postureCues.first(),
                        studioSoundLevel = 0.22f
                    )
                }
                sequenceJob = viewModelScope.launch {
                    val startMs = SystemClock.elapsedRealtime()
                    val endMs = startMs + totalSec * 1000L
                    var lastStage = -1
                    while (isActive && token == runToken) {
                        val now = SystemClock.elapsedRealtime()
                        if (now >= endMs) break
                        val elapsedFrac = ((now - startMs).toFloat() / (totalSec * 1000f)).coerceIn(0f, 1f)
                        val rem = ((endMs - now + 999L) / 1000L).toInt().coerceIn(0, totalSec)
                        val stage = (elapsedFrac * 3f).toInt().coerceIn(0, 2)
                        if (stage != lastStage) {
                            lastStage = stage
                            triggerHaptic(8)
                        }
                        _uiState.update {
                            it.copy(
                                guidedTimerRemainingSec = rem,
                                activeSyllable = "${stage + 1}/3",
                                breathPhaseProgress = elapsedFrac,
                                breathPhaseBeat = stage + 1,
                                breathPhaseTotalBeats = 3,
                                studioSoundLevel = 0.22f + 0.08f * sin(elapsedFrac * PI.toFloat() * 4f),
                                cueText = "${postureCues[stage]} · ${rem}s"
                            )
                        }
                        delay(80)
                    }
                    if (token != runToken) return@launch
                    val curr = _uiState.value
                    if (curr.activeRoutine != null && curr.isPlaying) {
                        advanceAutoSweep()
                    } else if (curr.routineWaitingForDirector && curr.activeRoutine != null) {
                        _uiState.update {
                            it.copy(
                                cuePhase = CuePhase.IDLE,
                                cueText = restoreIdleCueText(it),
                                guidedTimerRemainingSec = 0,
                                guidedTimerTotalSec = 0,
                                breathPhaseBeat = 0,
                                breathPhaseProgress = 0f,
                                studioSoundLevel = 0f
                            )
                        }
                        emitToast("Muestra de postura lista · Pulsa Iniciar fase")
                    } else {
                        triggerCelebration("Alineación corporal lista")
                        halt("Alineación corporal completada.", hard = true)
                    }
                }
                return
            }

            // Fase 2: Respiración (Inhala -> Contén -> Expulsa /s/-/sh/ -> Suelta)
            val inh = s.breathInhaleBeats.coerceIn(2, 8)
            val hld = s.breathHoldBeats.coerceIn(0, 8)
            val exh = s.breathExhaleBeats.coerceIn(4, 16)
            val rst = s.breathRestBeats.coerceIn(1, 4)
            val cycleBeats = inh + hld + exh + rst
            val bt = 60f / s.bpm
            val cycleSec = cycleBeats * bt
            val isSingleSample = !_uiState.value.isPlaying
            val numCycles = if (isSingleSample) 1 else {
                val targetSec = (stepOverride ?: ex.defaultGuidedSeconds).toFloat()
                (targetSec / cycleSec).roundToInt().coerceIn(2, 8)
            }
            val totalSec = (numCycles * cycleSec).roundToInt().coerceAtLeast(8)
            val leadSec = if (btActive) 0.26f else 0.05f
            if (btActive && s.breathPulseAudioEnabled) {
                synth.triggerBluetoothWarmup(0.24f)
            }

            _uiState.update {
                it.copy(
                    guidedTimerTotalSec = totalSec,
                    guidedTimerRemainingSec = totalSec,
                    cuePhase = CuePhase.BREATH,
                    breathPhase = BreathPhase.INHALE,
                    breathPhaseBeat = 1,
                    breathPhaseTotalBeats = inh,
                    breathPhaseProgress = 0f,
                    cueText = "Inhala 1/$inh · ${totalSec}s",
                    studioSoundLevel = 0.30f
                )
            }

            sequenceJob = viewModelScope.launch {
                val overallStartMs = SystemClock.elapsedRealtime() + (leadSec * 1000f).toLong() + btVisLatencyMs
                val cycleMs = (cycleSec * 1000f).toLong().coerceAtLeast(1000L)
                val overallEndMs = overallStartMs + numCycles * cycleMs

                for (cycle in 0 until numCycles) {
                    if (token != runToken) return@launch
                    val cycleAudioOffset = leadSec + cycle * cycleSec
                    val st = _uiState.value
                    if (st.breathPulseAudioEnabled) {
                        for (b in 0 until cycleBeats) {
                            val beatDelay = cycleAudioOffset + b * bt
                            when {
                                b < inh -> synth.playBreathPhaseTick(beatDelay, accent = (b == 0))
                                hld > 0 && b < inh + hld -> if (b == inh) synth.playBreathPhaseTick(beatDelay, accent = false)
                                b < inh + hld + exh -> {
                                    val eb = b - inh - hld
                                    if (st.breathContinuousMode) {
                                        if (eb == 0 && exh > 1) {
                                            synth.playBreathFricative(
                                                delaySec = beatDelay,
                                                durationSec = (exh - 1) * bt * 0.96f,
                                                isSh = false,
                                                accent = true
                                            )
                                        }
                                        if (eb == exh - 1) {
                                            synth.playBreathFricative(
                                                delaySec = beatDelay,
                                                durationSec = bt * 0.88f,
                                                isSh = true,
                                                accent = true
                                            )
                                        }
                                    } else {
                                        synth.playBreathFricative(
                                            delaySec = beatDelay,
                                            durationSec = (bt * 0.46f).coerceIn(0.15f, 0.36f),
                                            isSh = (eb == exh - 1),
                                            accent = (eb % 4 == 0)
                                        )
                                    }
                                }
                                else -> if (b == inh + hld + exh) synth.playBreathPhaseTick(beatDelay, accent = false)
                            }
                        }
                    }

                    val cycleStartVisMs = overallStartMs + cycle * cycleMs
                    val cycleEndVisMs = overallStartMs + (cycle + 1) * cycleMs
                    var lastBeatIdx = -1
                    while (isActive && token == runToken) {
                        val now = SystemClock.elapsedRealtime()
                        if (now >= cycleEndVisMs) break
                        val elapsedBeats = ((now - cycleStartVisMs).coerceAtLeast(0L) / (bt * 1000f))
                        val step = ChoralMethodology.computeBreathStep(elapsedBeats, inh, hld, exh, rst)
                        val globalBeat = (cycle * cycleBeats) + (elapsedBeats.toInt().coerceIn(0, cycleBeats - 1))
                        if (globalBeat != lastBeatIdx) {
                            lastBeatIdx = globalBeat
                            if (step.beatInPhase == 1 || (step.phase == BreathPhase.EXHALE && (step.beatInPhase - 1) % 4 == 0)) {
                                triggerHaptic(if (step.beatInPhase == 1) 10 else 6)
                            }
                        }
                        val remSec = ((overallEndMs - now + 999L) / 1000L).toInt().coerceIn(0, totalSec)
                        val cueTxt = when (step.phase) {
                            BreathPhase.INHALE -> "Inhala profundo · ${step.beatInPhase}/${step.totalBeatsInPhase}"
                            BreathPhase.HOLD -> "Mantén costillas abiertas · ${step.beatInPhase}/${step.totalBeatsInPhase}"
                            BreathPhase.EXHALE -> "Expulsa ${step.syllable} constante · ${step.beatInPhase}/${step.totalBeatsInPhase}"
                            BreathPhase.REST -> "Suelta el abdomen · ${step.beatInPhase}/${step.totalBeatsInPhase}"
                            BreathPhase.IDLE -> "Respiración · ${remSec}s"
                        }
                        val sndLvl = when (step.phase) {
                            BreathPhase.INHALE -> 0.25f + step.phaseProgress * 0.35f
                            BreathPhase.HOLD -> 0.55f
                            BreathPhase.EXHALE -> 0.72f - step.phaseProgress * 0.22f
                            BreathPhase.REST -> 0.18f
                            BreathPhase.IDLE -> 0.20f
                        }
                        _uiState.update {
                            it.copy(
                                guidedTimerRemainingSec = remSec,
                                activeSyllable = step.syllable,
                                breathPhase = step.phase,
                                breathPhaseBeat = step.beatInPhase,
                                breathPhaseTotalBeats = step.totalBeatsInPhase,
                                breathPhaseProgress = step.phaseProgress,
                                beatDotsTotal = step.beatDotsTotal,
                                beatDotsActive = step.beatDotsActive,
                                studioSoundLevel = sndLvl,
                                cueText = "$cueTxt · ${remSec}s"
                            )
                        }
                        delay(36)
                    }
                }
                if (token != runToken) return@launch
                val curr = _uiState.value
                if (curr.activeRoutine != null && curr.isPlaying) {
                    advanceAutoSweep()
                } else if (isSingleSample && curr.routineWaitingForDirector && curr.activeRoutine != null) {
                    _uiState.update {
                        it.copy(
                            cuePhase = CuePhase.IDLE,
                            cueText = restoreIdleCueText(it),
                            breathPhase = BreathPhase.IDLE,
                            breathPhaseBeat = 0,
                            breathPhaseProgress = 0f,
                            beatDotsActive = -1,
                            guidedTimerRemainingSec = 0,
                            guidedTimerTotalSec = 0,
                            studioSoundLevel = 0f
                        )
                    }
                    emitToast("Muestra respiratoria lista · Pulsa Iniciar fase")
                } else {
                    if (!isSingleSample) triggerCelebration("Respiración controlada lista")
                    halt(if (isSingleSample) "Muestra respiratoria completada." else "Ciclo de respiración completado.", hard = true)
                }
            }
            return
        }

        bluetoothAudioController.requestFocus()
        synth.ensureStarted()
        updateForegroundServiceNotification()
        val token = ++runToken
        val act = s.voices.indices.map { i -> s.satbEnabled[i] && fits(s.voices[i], s.rootMidi, s) }
        val men = act[0] || act[1]
        val wom = act[2] || act[3]
        val soloIdx = s.soloVoiceIndex
        val layers = mutableListOf<Int>()
        if (s.isDirectorView) {
            if (soloIdx != null && s.satbEnabled[soloIdx]) {
                layers.add(s.voices[soloIdx].shift)
            } else {
                when (s.directorFocus) {
                    DirectorFocus.WOMEN_ONLY -> layers.add(if (wom) 12 else 0)
                    DirectorFocus.MEN_ONLY -> layers.add(if (men) 0 else 12)
                    DirectorFocus.ALL, DirectorFocus.CHORD -> when (s.guideMode) {
                        GuideVoiceMode.BOTH -> {
                            if (men) layers.add(0)
                            if (wom) layers.add(12)
                        }
                        GuideVoiceMode.WOMEN -> layers.add(if (wom) 12 else 0)
                        GuideVoiceMode.MEN -> layers.add(if (men) 0 else 12)
                    }
                }
            }
        } else {
            layers.add(activeShift(s))
        }
        if (layers.isEmpty()) layers.add(0)

        val onlyWomenActive = layers.all { it >= 12 }
        val padMinMidi = if (onlyWomenActive) 60 else 48

        val bt = 60f / s.bpm
        val lead = when {
            seamlessFromPrevious -> 0.02f
            btActive -> 0.26f
            else -> 0.06f
        }
        if (!seamlessFromPrevious && btActive) {
            synth.triggerBluetoothWarmup(0.24f)
        }
        val pre = previousRootForTransition
        previousRootForTransition = null
        val patBeats = ex.totalBeats
        val isCR = s.coachEnabled && s.coachMode == CoachMode.CALL_RESPONSE
        val tailBeats = if (s.isPlaying && !isCR) 0f else ex.tailBeats
        val polyDiv = kotlin.math.sqrt(layers.size.toFloat().coerceAtLeast(1f))
        val poBeats = if (seamlessFromPrevious) 2f else 4f

        val guideScale = (0.45f + s.guideMix * 0.90f).coerceIn(0.35f, 1.35f)
        val padScale = (1.45f - s.guideMix * 1.10f).coerceIn(0.30f, 1.45f)

        if (pre != null) {
            val sh = layers.first()
            var b0 = pre + sh
            while (b0 < padMinMidi) b0 += 12
            var b1 = s.rootMidi + sh
            while (b1 < padMinMidi) b1 += 12
            if (seamlessFromPrevious) {
                // Exact 2-beat harmonic bridge between exercises (zero silence gap)
                if (s.cadenceEnabled) {
                    listOf(-5, 2, 7).forEach { iv ->
                        synth.playScheduledTone(b1 + iv, lead, bt * 0.95f, (0.085f * padScale).coerceIn(0.02f, 0.16f), s.a4Hz, s.timbre, isPad = true, freqHzOverride = toneFreq(b1 + iv, b1, s), releaseSec = 0.50f)
                    }
                    listOf(0, 7, 12).forEach { iv ->
                        synth.playScheduledTone(b1 + iv, lead + bt, bt * 1.12f, (0.095f * padScale).coerceIn(0.02f, 0.17f), s.a4Hz, s.timbre, isPad = true, freqHzOverride = toneFreq(b1 + iv, b1, s), releaseSec = 0.60f)
                    }
                } else {
                    listOf(0, 7).forEach { iv ->
                        synth.playScheduledTone(b1 + iv, lead, bt * 1.85f, (0.090f * padScale).coerceIn(0.02f, 0.16f), s.a4Hz, s.timbre, isPad = true, freqHzOverride = toneFreq(b1 + iv, b1, s), releaseSec = 0.55f)
                    }
                }
            } else if (s.cadenceEnabled) {
                // 4-beat start after a pitch change
                listOf(0, 7).forEach { iv -> synth.playScheduledTone(b0 + iv, lead, bt * 0.95f, (0.085f * padScale).coerceIn(0.02f, 0.16f), s.a4Hz, s.timbre, isPad = true, freqHzOverride = toneFreq(b0 + iv, b0, s), releaseSec = 0.55f) }
                listOf(-5, 2, 7).forEach { iv -> synth.playScheduledTone(b1 + iv, lead + bt, bt * 0.95f, (0.085f * padScale).coerceIn(0.02f, 0.16f), s.a4Hz, s.timbre, isPad = true, freqHzOverride = toneFreq(b1 + iv, b1, s), releaseSec = 0.55f) }
                listOf(0, 7, 12).forEach { iv -> synth.playScheduledTone(b1 + iv, lead + 2f * bt, bt * 1.85f, (0.095f * padScale).coerceIn(0.02f, 0.17f), s.a4Hz, s.timbre, isPad = true, freqHzOverride = toneFreq(b1 + iv, b1, s), releaseSec = 0.65f) }
            } else {
                layers.forEach { lSh ->
                    synth.playScheduledTone(pre + lSh, lead, bt * 0.9f, (0.18f / polyDiv) * guideScale, s.a4Hz, s.timbre, isPad = true, freqHzOverride = toneFreq(pre + lSh, pre + lSh, s), releaseSec = 0.55f)
                    synth.playScheduledTone(s.rootMidi + lSh, lead + 2f * bt, bt * 1.85f, (0.20f / polyDiv) * guideScale, s.a4Hz, s.timbre, isPad = false, syllable = "OO", freqHzOverride = toneFreq(s.rootMidi + lSh, s.rootMidi + lSh, s), releaseSec = 0.60f)
                }
            }
        } else {
            val sh = layers.first()
            var base = s.rootMidi + sh - if (onlyWomenActive) 0 else 12
            while (base < padMinMidi) base += 12
            listOf(0, 7).forEach { iv ->
                synth.playScheduledTone(base + iv, lead, bt * (poBeats - 0.15f), (0.095f * padScale).coerceIn(0.02f, 0.17f), s.a4Hz, s.timbre, isPad = true, freqHzOverride = toneFreq(base + iv, base, s), releaseSec = 0.55f)
            }
        }

        // Exact acoustic metronome count-in: 4 beats on start, 2 beats between exercises
        if (s.breathPulseAudioEnabled) {
            if (poBeats >= 4f) {
                synth.playMetronomeClick(lead, accent = true, withAirCue = false)
                synth.playMetronomeClick(lead + bt, accent = false, withAirCue = false)
                synth.playMetronomeClick(lead + 2f * bt, accent = false, withAirCue = false)
                synth.playMetronomeClick(lead + 3f * bt, accent = true, withAirCue = true)
            } else {
                synth.playMetronomeClick(lead, accent = false, withAirCue = false)
                synth.playMetronomeClick(lead + bt, accent = true, withAirCue = true)
            }
        }

        val poSec = poBeats * bt

        if (s.accompanimentEnabled) {
            if (s.isDirectorView && s.satbChordMode && soloIdx == null && s.directorFocus != DirectorFocus.WOMEN_ONLY && s.directorFocus != DirectorFocus.MEN_ONLY) {
                val pans = listOf(-0.48f, -0.16f, 0.16f, 0.48f)
                val hasMinor = ex.events.any { it.notes.contains(3) }
                if (hasMinor) {
                    var accBeat = 0f
                    ex.events.forEach { ev ->
                        val chord = satbChordNotes(s, s.rootMidi, minorThird = ev.notes.contains(3))
                        val cVol = ((if (isCR) 0.05f else 0.065f) * padScale / kotlin.math.sqrt(chord.size.toFloat().coerceAtLeast(1f))).coerceIn(0.015f, 0.14f)
                        chord.forEachIndexed { idx, n ->
                            synth.playScheduledTone(
                                midi = n,
                                delaySec = lead + poSec + accBeat * bt,
                                durationSec = ev.beats * bt * 0.94f,
                                volume = cVol,
                                a4Hz = s.a4Hz,
                                timbre = s.timbre,
                                isPad = true,
                                stereoPan = pans.getOrElse(idx) { 0f },
                                freqHzOverride = toneFreq(n, s.rootMidi, s),
                                releaseSec = 0.42f
                            )
                        }
                        accBeat += ev.beats
                    }
                } else {
                    val chord = satbChordNotes(s, s.rootMidi, minorThird = false)
                    val cVol = ((if (isCR) 0.05f else 0.065f) * padScale / kotlin.math.sqrt(chord.size.toFloat().coerceAtLeast(1f))).coerceIn(0.015f, 0.14f)
                    chord.forEachIndexed { idx, n ->
                        synth.playScheduledTone(
                            midi = n,
                            delaySec = lead + poSec,
                            durationSec = patBeats * bt * 0.96f,
                            volume = cVol,
                            a4Hz = s.a4Hz,
                            timbre = s.timbre,
                            isPad = true,
                            stereoPan = pans.getOrElse(idx) { 0f },
                            freqHzOverride = toneFreq(n, s.rootMidi, s),
                            releaseSec = 0.65f
                        )
                    }
                }
            } else {
                var base = s.rootMidi + layers.first() - if (onlyWomenActive) 0 else 12
                while (base < padMinMidi) base += 12
                val pVol = ((if (isCR) 0.06f else 0.075f) * padScale).coerceIn(0.015f, 0.15f)
                listOf(0, 7).forEach { iv ->
                    synth.playScheduledTone(base + iv, lead + poSec, patBeats * bt * 0.96f, pVol, s.a4Hz, s.timbre, isPad = true, freqHzOverride = toneFreq(base + iv, base, s), releaseSec = 0.65f)
                }
            }
        }

        // Disable sluggish portamento on fast agility runs or brisk tempos (>= 96 BPM)
        val usePortamento = s.portamentoEnabled && ex.style == ExerciseStyle.LEGATO && ex.id != "agility_scale" && s.bpm < 96
        layers.forEach { sh ->
            var offB = 0f
            var prevFreqHz: Double? = null
            val panForLayer = when {
                soloIdx == 0 -> -0.34f
                soloIdx == 1 -> -0.12f
                soloIdx == 2 -> 0.12f
                soloIdx == 3 -> 0.34f
                layers.size > 1 && sh >= 12 -> 0.20f
                layers.size > 1 && sh < 12 -> -0.20f
                else -> 0f
            }
            for ((evIdx, ev) in ex.events.withIndex()) {
                val durSec = (ev.staccatoSecFactor ?: (ev.beats * 0.94f)) * bt
                val vol = ((0.22f / kotlin.math.sqrt(ev.notes.size.toFloat())) / polyDiv) * guideScale
                val primaryTargetMidi = s.rootMidi + sh + ev.notes.first()
                val primaryFreqHz = toneFreq(primaryTargetMidi, s.rootMidi + sh, s)
                ev.notes.forEachIndexed { nIdx, n ->
                    val targetMidi = s.rootMidi + sh + n
                    val fHz = toneFreq(targetMidi, s.rootMidi + sh, s)
                    val glideFrom = if (usePortamento && evIdx > 0 && nIdx == 0) prevFreqHz else null
                    val glideSec = if (glideFrom != null) (durSec * 0.28f).coerceIn(0.03f, 0.085f) else 0f
                    synth.playScheduledTone(
                        midi = targetMidi,
                        delaySec = lead + poSec + offB * bt,
                        durationSec = durSec,
                        volume = vol,
                        a4Hz = s.a4Hz,
                        timbre = s.timbre,
                        isPad = false,
                        syllable = ev.syllable,
                        stereoPan = panForLayer,
                        freqHzOverride = fHz,
                        glideFromFreqHz = glideFrom,
                        glideDurationSec = glideSec,
                        releaseSec = if (ex.style == ExerciseStyle.STACCATO) 0.18f else 0.34f
                    )
                }
                prevFreqHz = primaryFreqHz
                offB += ev.beats
            }
        }

        val breathB = 2f

        if (isCR) {
            var base = s.rootMidi + layers.first() - if (onlyWomenActive) 0 else 12
            while (base < padMinMidi) base += 12
            synth.playScheduledTone(base, lead + poSec + (patBeats + breathB) * bt, bt * 0.8f, (0.06f * padScale).coerceIn(0.015f, 0.12f), s.a4Hz, s.timbre, isPad = true, releaseSec = 0.55f)
            if (s.breathPulseAudioEnabled) {
                synth.playMetronomeClick(lead + poSec + patBeats * bt, accent = false, withAirCue = false)
                synth.playMetronomeClick(lead + poSec + (patBeats + 1f) * bt, accent = true, withAirCue = true)
            }
        }

        val startClockMs = SystemClock.elapsedRealtime()
        val tpMs = startClockMs + (lead * 1000f).toLong() + btVisLatencyMs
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
                val curBeat = ChoralMethodology.coachCursorBeat(
                    nowMs = now,
                    t0Ms = t0Ms,
                    tSingMs = tSingMs,
                    patternBeats = patBeats,
                    beatDurationMs = coachBeatDurationMs,
                    isCallAndResponse = isCR
                )
                val inSing = (isCR && now >= tSingMs) || (!isCR && now >= t0Ms && s.coachEnabled)
                val sndLevel = when {
                    now < t0Ms -> 0.24f + 0.18f * abs(sin(prepProg * PI.toFloat() * 2f))
                    curBeat in 0f..patBeats -> (0.58f + 0.28f * abs(sin(curBeat * PI.toFloat()))).coerceIn(0.35f, 0.92f)
                    else -> 0.22f
                }
                _uiState.update {
                    it.copy(
                        melodyAnimActive = true,
                        melodyPrepProgress = prepProg,
                        melodyCurrentBeat = curBeat,
                        melodyInSing = inSing,
                        studioSoundLevel = sndLevel
                    )
                }
                delay(28)
            }
        }

        sequenceJob = viewModelScope.launch {
            delay((lead * 1000f).toLong() + btVisLatencyMs)
            if (token != runToken) return@launch
            val litStart = s.voices.indices.filter { i -> s.satbEnabled[i] && fits(s.voices[i], s.rootMidi, s) }.map { s.rootMidi + s.voices[it].shift }.toSet()
            if (poBeats >= 4f) {
                triggerHaptic(9)
                _uiState.update { it.copy(cueText = "Cuenta… 1", cuePhase = CuePhase.BREATH, beatDotsTotal = 4, beatDotsActive = 0, litNotes = litStart) }
                delay((bt * 1000f).toLong())
                if (token != runToken) return@launch
                triggerHaptic(6)
                _uiState.update { it.copy(cueText = "Cuenta… 2", beatDotsActive = 1) }
                delay((bt * 1000f).toLong())
                if (token != runToken) return@launch
                triggerHaptic(6)
                _uiState.update { it.copy(cueText = "Respira… 3", beatDotsActive = 2) }
                delay((bt * 1000f).toLong())
                if (token != runToken) return@launch
                triggerHaptic(8)
                _uiState.update { it.copy(cueText = "Respira… 4", beatDotsActive = 3) }
                delay((bt * 1000f).toLong())
                if (token != runToken) return@launch
            } else {
                triggerHaptic(7)
                _uiState.update { it.copy(cueText = "Respira… 1", cuePhase = CuePhase.BREATH, beatDotsTotal = 2, beatDotsActive = 0, litNotes = litStart) }
                delay((bt * 1000f).toLong())
                if (token != runToken) return@launch
                triggerHaptic(7)
                _uiState.update { it.copy(cueText = "Respira… 2", beatDotsActive = 1) }
                delay((bt * 1000f).toLong())
                if (token != runToken) return@launch
            }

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
            triggerHaptic(if (_uiState.value.activeRegister == VocalRegister.PASSAGGIO) 14 else 11)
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
                triggerHaptic(7)
                _uiState.update { it.copy(litNotes = emptySet(), cueText = "Respira… 1", cuePhase = CuePhase.BREATH, beatDotsTotal = 2, beatDotsActive = 0) }
                delay((bt * 1000f).toLong())
                if (token != runToken) return@launch
                _uiState.update { it.copy(cueText = "Respira… 2", cuePhase = CuePhase.BREATH, beatDotsActive = 1) }
                delay((bt * 1000f).toLong())
                if (token != runToken) return@launch

                coachSamplesInternal.clear()
                coachListeningActive = true
                if (s.coachMode != CoachMode.DEMO) {
                    pitchDetector.setPhraseCaptureEnabled(true, resetBuffer = true)
                }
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

            if (tailBeats > 0.01f) {
                _uiState.update {
                    it.copy(
                        litNotes = emptySet(),
                        activeSyllable = ex.events.firstOrNull()?.syllable ?: "BRRR",
                        cueText = if (it.isPlaying) "Enlace…" else "Toca para empezar",
                        cuePhase = CuePhase.IDLE
                    )
                }
                delay((tailBeats * bt * 1000f).toLong())
                if (token != runToken) return@launch
            }

            animJob?.cancel()
            _uiState.update { it.copy(melodyAnimActive = false, melodyCurrentBeat = -1f, melodyInSing = false, studioSoundLevel = 0f) }

            if (_uiState.value.isPlaying) {
                advanceAutoSweep()
            } else {
                _uiState.update { curr ->
                    curr.copy(
                        litNotes = emptySet(),
                        beatDotsActive = -1,
                        cuePhase = CuePhase.IDLE,
                        cueText = restoreIdleCueText(curr)
                    )
                }
            }
        }
    }

    private fun advanceToNextRoutineStepOrFinish(s: VocalCorUiState, routine: VocalRoutine) {
        val nextStepIdx = s.routineStepIndex + 1
        if (nextStepIdx >= routine.steps.size) {
            stopRoutine()
            playResolvedFinalChord(_uiState.value)
            triggerCelebration("Rutina completada · ${routine.name}")
            halt("Rutina «${routine.name}» completada.", hard = false)
            return
        }
        val prevR = s.rootMidi
        val nextEx = ChoralCatalog.exercises[routine.steps[nextStepIdx].exerciseIndex]
        if (s.directorStepPauseEnabled) {
            runToken++
            sequenceJob?.cancel()
            animJob?.cancel()
            synth.stopSequenceTones()
            PlaybackForegroundService.stop(appContext)
            _uiState.update { curr ->
                val updated = applyRoutineStepToState(
                    curr.copy(
                        routineStepIndex = nextStepIdx,
                        routineStepRepeatCount = 0,
                        isPlaying = false,
                        routineWaitingForDirector = true
                    ),
                    routine.steps[nextStepIdx],
                    prevR
                )
                val act = updated.voices.indices.map { i -> updated.satbEnabled[i] && fits(updated.voices[i], updated.rootMidi, updated) }
                val (aTxt, aLvl) = computeAlert(updated, updated.rootMidi, act, act, false)
                updated.copy(
                    dirAlertText = aTxt,
                    dirAlertLevel = aLvl,
                    cueText = "Explica la fase ${nextStepIdx + 1} al coro",
                    cuePhase = CuePhase.IDLE,
                    beatDotsActive = -1,
                    melodyAnimActive = false,
                    studioSoundLevel = 0f,
                    breathPhase = BreathPhase.IDLE
                )
            }
            emitToast("Pausa de director · Explica «${nextEx.name}» al coro")
            return
        }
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
        emitToast("Siguiente fase: ${nextEx.name}")
        if (s.manualJumpAlert && prevR != _uiState.value.rootMidi) previousRootForTransition = prevR
        launchCurrentPattern(seamlessFromPrevious = !nextEx.isGuidedOnly)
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
                advanceToNextRoutineStepOrFinish(s, routine)
                return
            } else {
                _uiState.update { it.copy(routineStepRepeatCount = nextRepeat) }
            }
        }

        if (s.lockPitch) {
            previousRootForTransition = null
            launchCurrentPattern(seamlessFromPrevious = true)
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
            if (!anyFit(candidate, s)) {
                candidate = s.rootMidi
            }
        } else if (nextDir > 0 && !anyFit(candidate, s)) {
            if (s.sweepDirection != SweepDirection.UP_DOWN) {
                if (routine != null) {
                    advanceToNextRoutineStepOrFinish(s, routine)
                    return
                }
                _uiState.update { it.copy(sweepCompletedCycle = true) }
                playResolvedFinalChord(s)
                triggerCelebration("Recorrido agudo completado")
                halt("Recorrido agudo terminado.", hard = false)
                return
            }
            nextDir = -1
            hasReversed = true
            reversedDown = true
            candidate = s.rootMidi - s.stepSemitones
            if (!anyFit(candidate, s)) {
                if (routine != null) {
                    advanceToNextRoutineStepOrFinish(s, routine)
                    return
                }
                _uiState.update { it.copy(sweepCompletedCycle = true) }
                playResolvedFinalChord(s)
                triggerCelebration("Recorrido vocal completo")
                halt("Recorrido terminado.", hard = false)
                return
            }
        } else if (nextDir < 0 && !anyFit(candidate, s)) {
            if (routine != null) {
                advanceToNextRoutineStepOrFinish(s, routine)
                return
            }
            _uiState.update { it.copy(sweepCompletedCycle = true) }
            playResolvedFinalChord(s)
            triggerCelebration(if (hasReversed) "¡Calentamiento completo!" else "Descenso al registro grave listo")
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
        launchCurrentPattern(seamlessFromPrevious = true)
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
        tunerNoteWindow.clear()
        tunerCurrentNoteSamples.clear()
        tunerPhraseSamples.clear()
        tunerTimeWindow.clear()
        tunerLastMidi = null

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
                tunerTimeSeries = emptyList(),
                tunerConfidence = TunerConfidence.HIGH,
                tunerDriftCents = null,
                tunerNoteAccuracyCents = null,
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
        val expectUpperSection = (s.soloVoiceIndex != null && s.soloVoiceIndex >= 2) ||
            s.role == UserRole.SOPRANO ||
            (s.isDirectorView && s.directorFocus == DirectorFocus.WOMEN_ONLY)
        val expectLowerSection = (s.soloVoiceIndex != null && s.soloVoiceIndex <= 1) ||
            s.role == UserRole.BASS ||
            (s.isDirectorView && s.directorFocus == DirectorFocus.MEN_ONLY)
        val (status, txt) = when {
            abs(diff) <= 0.35f -> CoachStatus.OK to "✓ Bien ($sungName)"
            oct != 0 && abs(rest) <= 0.45f -> CoachStatus.OCT to when {
                oct < 0 && expectUpperSection -> "▲ 1 octava abajo ($sungName) · Sube al registro agudo"
                oct > 0 && expectLowerSection -> "▼ 1 octava arriba ($sungName) · Canta en tu octava grave"
                oct > 0 -> "▼ Canta ${abs(oct)} octava abajo"
                else -> "▲ Canta ${abs(oct)} octava arriba"
            }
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
        val preDelay = btPreRollSec(s, 0.04f)
        val fRoot = toneFreq(root, root, s)
        val fTop = toneFreq(top, root, s)
        if (s.earHarmonicMode) {
            synth.playScheduledTone(root, preDelay, 1.35f, 0.20f, s.a4Hz, s.timbre, isPad = false, syllable = "AA", freqHzOverride = fRoot)
            synth.playScheduledTone(top, preDelay, 1.35f, 0.20f, s.a4Hz, s.timbre, isPad = false, syllable = "AA", freqHzOverride = fTop)
        } else {
            synth.playScheduledTone(root, preDelay, 0.68f, 0.22f, s.a4Hz, s.timbre, isPad = false, syllable = "AA", freqHzOverride = fRoot)
            synth.playScheduledTone(top, preDelay + 0.72f, 0.90f, 0.22f, s.a4Hz, s.timbre, isPad = false, syllable = "AA", freqHzOverride = fTop)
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
        if (_uiState.value.isPlaying || sequenceJob?.isActive == true) {
            halt("", hard = true)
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
                updateTunerVerdict(freq, rmsLevel = 0.09f)
                delay(60)
            }
            stopMicInternal()
        }
    }

    private fun startTunerMic() {
        if (_uiState.value.isPlaying || sequenceJob?.isActive == true) {
            halt("", hard = true)
        }
        stopMicInternal()
        val s = _uiState.value
        val waitMs = if (s.tunerListenBeforeMeasure) giveReferenceNote(s.tunerTargetMidi) else 0L
        val btExtraMs = if (waitMs > 0L && (s.bluetoothSpeakerMode || s.bluetoothOutputDetected)) s.bluetoothLatencyMs.toLong() + 180L else 200L

        _uiState.update {
            it.copy(
                tunerMicActive = true,
                tunerMicStateLabel = "Activo",
                tunerVerdictState = VerdictState.NEUTRAL,
                tunerVerdictTitle = if (waitMs > 0) "Escucha ${NoteHelper.noteName(s.tunerTargetMidi, s.noteNotation)}…" else "Canta ${NoteHelper.noteName(s.tunerTargetMidi, s.noteNotation)}",
                tunerVerdictSubtitle = if (waitMs > 0) "Enseguida medimos tu voz" else "Micrófono activo…"
            )
        }

        val listenAfterElapsed = SystemClock.elapsedRealtime() + waitMs + if (waitMs > 0L) btExtraMs else 0L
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
                    updateTunerVerdict(reading.frequencyHz, reading.rmsLevel)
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

    private fun updateTunerVerdict(freqHz: Float?, rmsLevel: Float = 0.08f) {
        val s = _uiState.value
        val exp = s.tunerTargetMidi
        val nowMs = SystemClock.elapsedRealtime()

        if (freqHz == null) {
            val wasVoiced = tunerInVoicedSegment
            if (wasVoiced && tunerCurrentNoteSamples.isNotEmpty()) {
                val noteMean = tunerCurrentNoteSamples.average().toFloat()
                tunerNoteWindow.addLast(noteMean)
                while (tunerNoteWindow.size > 8) tunerNoteWindow.removeFirst()
            }
            val delayedSummary = if (wasVoiced && s.tunerShowAfterPhrase && tunerPhraseSamples.size >= 5) {
                val meanAbs = tunerPhraseSamples.map { abs(it) }.average().roundToInt()
                val meanSigned = tunerPhraseSamples.average().roundToInt()
                val signStr = if (meanSigned >= 0) "+$meanSigned" else "$meanSigned"
                "Frase medida: precisión ±$meanAbs cents · deriva $signStr cents"
            } else {
                s.tunerDelayedSummaryText
            }
            tunerCurrentNoteSamples.clear()
            tunerPhraseSamples.clear()
            tunerLastMidi = null
            tunerSmoothCents = 0f
            tunerTimedCents.clear()
            tunerOnsetCents.clear()
            tunerInVoicedSegment = false
            tunerScoopDetected = false

            if (tunerTimeWindow.isEmpty() || tunerTimeWindow.last().second != null) {
                tunerTimeWindow.addLast(nowMs to null)
            }
            while (tunerTimeWindow.isNotEmpty() && nowMs - tunerTimeWindow.first().first > 5500L) {
                tunerTimeWindow.removeFirst()
            }

            val driftAvg = if (tunerNoteWindow.isNotEmpty()) tunerNoteWindow.average().toFloat() else null
            val hist = (s.tunerHistory + null).takeLast(65)
            _uiState.update {
                it.copy(
                    tunerCents = null,
                    tunerDetectedNote = null,
                    tunerVibratoLabel = null,
                    tunerScoopWarning = null,
                    tunerHistory = hist,
                    tunerTimeSeries = tunerTimeWindow.toList(),
                    tunerConfidence = TunerConfidence.HIGH,
                    tunerDriftCents = driftAvg,
                    tunerDelayedSummaryText = delayedSummary,
                    hasSelfRecording = pitchDetector.hasCapturedAudio(),
                    tunerVerdictState = VerdictState.NEUTRAL,
                    tunerVerdictTitle = "Canta ${NoteHelper.noteName(exp, s.noteNotation)}",
                    tunerVerdictSubtitle = "Silencio"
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

        val leapSemitones = tunerLastMidi?.let { abs(d - it) } ?: 0.0
        tunerLastMidi = d
        val confidence = when {
            rmsLevel < 0.014f || leapSemitones > 10.0 -> TunerConfidence.LOW
            rmsLevel < 0.032f || leapSemitones > 4.5 -> TunerConfidence.MEDIUM
            else -> TunerConfidence.HIGH
        }

        if (leapSemitones > 1.5 && tunerCurrentNoteSamples.size >= 4) {
            tunerNoteWindow.addLast(tunerCurrentNoteSamples.average().toFloat())
            while (tunerNoteWindow.size > 8) tunerNoteWindow.removeFirst()
            tunerCurrentNoteSamples.clear()
        }
        tunerCurrentNoteSamples.add(rawCents)
        if (tunerCurrentNoteSamples.size > 48) tunerCurrentNoteSamples.removeAt(0)
        tunerPhraseSamples.add(rawCents)
        if (tunerPhraseSamples.size > 160) tunerPhraseSamples.removeAt(0)

        tunerTimeWindow.addLast(nowMs to rawCents.coerceIn(-60f, 60f))
        while (tunerTimeWindow.isNotEmpty() && nowMs - tunerTimeWindow.first().first > 5500L) {
            tunerTimeWindow.removeFirst()
        }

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
                extent < 11f -> "Emisión estable"
                rateHz in 4.0f..7.8f && extent in 11f..68f ->
                    "Vibrato ${String.format("%.1f", rateHz)} Hz"
                else -> "Oscilación activa"
            }
        } else {
            null
        }

        val tolSemis = s.tunerToleranceCents / 100.0
        val (state, title) = when {
            abs(diff) <= tolSemis -> VerdictState.OK to "Dentro de tolerancia (${if (cents >= 0) "+" else ""}$cents cents)"
            oct != 0 && abs(rest) <= tolSemis -> {
                val oTxt = if (abs(oct) == 1) "Una octava" else "${abs(oct)} octavas"
                VerdictState.BAD to if (oct > 0) "▼ $oTxt arriba: canta más grave" else "▲ $oTxt abajo: canta más agudo"
            }
            abs(diff) > 0.40 -> {
                val q = diff.roundToInt()
                val msg = if (abs(q) in 1..6) {
                    "${if (q > 0) "▼" else "▲"} ${abs(q)} semitono${if (abs(q) == 1) "" else "s"} ${if (q > 0) "arriba" else "abajo"}"
                } else if (abs(diff) <= 1.0) {
                    if (diff > 0) "Alta (+${rawCents.roundToInt()} cents)" else "Baja (${rawCents.roundToInt()} cents)"
                } else {
                    "Nota alejada"
                }
                VerdictState.BAD to msg
            }
            else -> {
                VerdictState.NEUTRAL to if (rawCents > 0) "Ligeramente alta" else "Ligeramente baja"
            }
        }

        val noteAcc = if (tunerCurrentNoteSamples.isNotEmpty()) {
            tunerCurrentNoteSamples.map { abs(it) }.average().toFloat()
        } else null
        val liveDrift = if (tunerNoteWindow.isNotEmpty()) {
            ((tunerNoteWindow.sum() + rawCents) / (tunerNoteWindow.size + 1))
        } else rawCents

        _uiState.update {
            it.copy(
                tunerCents = rawCents,
                tunerDetectedNote = sung,
                tunerVibratoLabel = vibLabel,
                tunerScoopWarning = if (tunerScoopDetected) "Arrastre ascendente al inicio" else null,
                tunerHistory = hist,
                tunerTimeSeries = tunerTimeWindow.toList(),
                tunerConfidence = confidence,
                tunerNoteAccuracyCents = noteAcc,
                tunerDriftCents = liveDrift,
                hasSelfRecording = pitchDetector.hasCapturedAudio(),
                tunerVerdictState = state,
                tunerVerdictTitle = title,
                tunerVerdictSubtitle = "Detectada: $sung (${freqHz.roundToInt()} Hz) · Objetivo: ${NoteHelper.noteName(exp, s.noteNotation)}"
            )
        }
    }

    // --- 3-Step Vocal Range Test ---
    private fun startRangeTestMic() {
        if (_uiState.value.isPlaying || sequenceJob?.isActive == true) {
            halt("", hard = true)
        }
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
                    val updatedZones = curr.passaggioZones.toMutableList()
                    val defZone = ChoralCatalog.defaultPassaggioZones[vi]
                    val estFirst = ((comf + hi) / 2).coerceIn(defZone.firstPassaggioMidi - 2, defZone.firstPassaggioMidi + 2)
                    val estSecond = (estFirst + (defZone.secondPassaggioMidi - defZone.firstPassaggioMidi)).coerceIn(estFirst + 2, 82)
                    updatedZones[vi] = PassaggioZone(estFirst, estSecond)
                    curr.copy(voices = updatedVoices, passaggioZones = updatedZones)
                }
                stopMicInternal()
                _uiState.update {
                    it.copy(
                        rangeTestResultTitle = "Tu perfil: ${classification.profileName}",
                        rangeTestResultSubtitle = "Cuerda coral: ${_uiState.value.voices[vi].fullName} (Grave ${NoteHelper.noteName(lo, it.noteNotation)} · Centro ${NoteHelper.noteName(comf, it.noteNotation)} · Agudo ${NoteHelper.noteName(hi, it.noteNotation)})"
                    )
                }
                setRole(classification.role, applyDefaults = false)
                triggerCelebration("Perfil vocal calibrado · ${classification.profileName}")
                emitToast("Perfil: ${classification.profileName} → ${_uiState.value.voices[vi].fullName}")
            }
        }
    }

    fun cancelRangeTest() {
        stopMicInternal()
    }
}
