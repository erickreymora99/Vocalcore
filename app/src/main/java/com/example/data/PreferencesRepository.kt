package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AmbienceType
import com.example.model.ChoralCatalog
import com.example.model.DirectorFocus
import com.example.model.GuideVoiceMode
import com.example.model.NoteHelper
import com.example.model.NoteNotation
import com.example.model.SweepDirection
import com.example.model.ThemeMode
import com.example.model.TimbreType
import com.example.model.TuningSystem
import com.example.model.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "vocalcor_prefs")

data class StoredSettings(
    val role: UserRole = UserRole.SOLO,
    val themeMode: ThemeMode = ThemeMode.AUTO,
    val noteNotation: NoteNotation = NoteNotation.LATIN,
    val timbre: TimbreType = TimbreType.PIANO,
    val ambience: AmbienceType = AmbienceType.ROOM,
    val tuningSystem: TuningSystem = TuningSystem.EQUAL,
    val a4Hz: Int = 440,
    val bpm: Int = 92,
    val exerciseIndex: Int = 0,
    val stepSemitones: Int = 1,
    val sweepDirection: SweepDirection = SweepDirection.UP_DOWN,
    val guideVoiceMode: GuideVoiceMode = GuideVoiceMode.MEN,
    val bridgeEnabled: Boolean = false,
    val cadenceEnabled: Boolean = true,
    val manualJumpAlert: Boolean = true,
    val hapticEnabled: Boolean = true,
    val accompanimentEnabled: Boolean = true,
    val guideMix: Float = 0.60f,
    val satbChordMode: Boolean = false,
    val directorFocus: DirectorFocus = DirectorFocus.ALL,
    val welcomeChimeEnabled: Boolean = true,
    val lastWelcomeChimeMs: Long = 0L,
    val welcomeIntroRev: Int = 0,
    val wideStereoChoir: Boolean = true,
    val portamentoEnabled: Boolean = true,
    val breathPulseEnabled: Boolean = true,
    val backgroundPlaybackEnabled: Boolean = false,
    val showPiano: Boolean = false,
    val showSatb: Boolean = false,
    val showControls: Boolean = false,
    val pedagogyOpen: Boolean = false,
    val satbEnabled: List<Boolean> = listOf(true, true, true, true),
    val voiceLowBounds: List<Int> = ChoralCatalog.defaultVoices.map { it.loFull },
    val voiceHighBounds: List<Int> = ChoralCatalog.defaultVoices.map { it.hiFull },
    val customSoundFontName: String? = null,
    val onboardingCompleted: Boolean = false,
    val bluetoothSpeakerMode: Boolean = false,
    val monoSpeakerOutput: Boolean = false,
    val bluetoothLatencyMs: Int = 180,
    val directorStepPauseEnabled: Boolean = true,
    val breathInhaleBeats: Int = 4,
    val breathHoldBeats: Int = 2,
    val breathExhaleBeats: Int = 4,
    val breathRestBeats: Int = 2,
    val breathContinuousMode: Boolean = false,
    val breathCompletedCycles: Int = 0,
    val directorSessionNote: String = "",
    val tunerToleranceCents: Int = 15,
    val tunerShowAfterPhrase: Boolean = false,
    val sovtDurationSec: Int = 75,
    val showEvidenceLevel: Boolean = false,
    val vowelIpaPreference: com.example.model.VowelIpaPreference = com.example.model.VowelIpaPreference.PURE_ES,
    val vowelModificationEnabled: Boolean = true,
    val passaggioZones: List<com.example.model.PassaggioZone> = ChoralCatalog.defaultPassaggioZones,
    val autoDemoFirstRep: Boolean = false,
    val satbVoiceWeights: List<Float> = listOf(1.0f, 1.0f, 1.0f, 1.0f)
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val ROLE = stringPreferencesKey("role")
        val THEME = stringPreferencesKey("theme")
        val NOTATION = stringPreferencesKey("notation")
        val TIMBRE = stringPreferencesKey("timbre")
        val AMBIENCE = stringPreferencesKey("ambience")
        val TUNING_SYSTEM = stringPreferencesKey("tuning_system")
        val A4_HZ = intPreferencesKey("a4_hz")
        val BPM = intPreferencesKey("bpm")
        val EXERCISE_INDEX = intPreferencesKey("exercise_index")
        val STEP_SEMITONES = intPreferencesKey("step_semitones")
        val SWEEP_DIR = stringPreferencesKey("sweep_dir")
        val GUIDE_MODE = stringPreferencesKey("guide_mode")
        val BRIDGE = booleanPreferencesKey("bridge")
        val CADENCE = booleanPreferencesKey("cadence")
        val MANUAL_ALERT = booleanPreferencesKey("manual_alert")
        val HAPTIC = booleanPreferencesKey("haptic")
        val ACCOMPANIMENT = booleanPreferencesKey("accompaniment")
        val GUIDE_MIX = floatPreferencesKey("guide_mix")
        val SATB_CHORD_MODE = booleanPreferencesKey("satb_chord_mode")
        val DIRECTOR_FOCUS = stringPreferencesKey("director_focus")
        val WELCOME_CHIME_ENABLED = booleanPreferencesKey("welcome_chime_enabled")
        val LAST_WELCOME_CHIME_MS = longPreferencesKey("last_welcome_chime_ms")
        val WELCOME_INTRO_REV = intPreferencesKey("welcome_intro_rev")
        val WIDE_STEREO_CHOIR = booleanPreferencesKey("wide_stereo_choir")
        val PORTAMENTO_ENABLED = booleanPreferencesKey("portamento_enabled")
        val BREATH_PULSE_ENABLED = booleanPreferencesKey("breath_pulse_enabled")
        val BG_PLAYBACK = booleanPreferencesKey("bg_playback")
        val SHOW_PIANO = booleanPreferencesKey("show_piano")
        val SHOW_SATB = booleanPreferencesKey("show_satb")
        val SHOW_CONTROLS = booleanPreferencesKey("show_controls")
        val PEDAGOGY_OPEN = booleanPreferencesKey("pedagogy_open")
        val SATB_MASK = stringPreferencesKey("satb_mask")
        val VOICE_LOWS = stringPreferencesKey("voice_lows")
        val VOICE_HIGHS = stringPreferencesKey("voice_highs")
        val CUSTOM_SF2_NAME = stringPreferencesKey("custom_sf2_name")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val BT_SPEAKER_MODE = booleanPreferencesKey("bt_speaker_mode")
        val MONO_SPEAKER_OUTPUT = booleanPreferencesKey("mono_speaker_output")
        val BT_LATENCY_MS = intPreferencesKey("bt_latency_ms")
        val DIRECTOR_STEP_PAUSE = booleanPreferencesKey("director_step_pause")
        val BREATH_INHALE_BEATS = intPreferencesKey("breath_inhale_beats")
        val BREATH_HOLD_BEATS = intPreferencesKey("breath_hold_beats")
        val BREATH_EXHALE_BEATS = intPreferencesKey("breath_exhale_beats")
        val BREATH_REST_BEATS = intPreferencesKey("breath_rest_beats")
        val BREATH_CONTINUOUS_MODE = booleanPreferencesKey("breath_continuous_mode")
        val BREATH_COMPLETED_CYCLES = intPreferencesKey("breath_completed_cycles")
        val DIRECTOR_SESSION_NOTE = stringPreferencesKey("director_session_note")
        val TUNER_TOLERANCE_CENTS = intPreferencesKey("tuner_tolerance_cents")
        val TUNER_SHOW_AFTER_PHRASE = booleanPreferencesKey("tuner_show_after_phrase")
        val SOVT_DURATION_SEC = intPreferencesKey("sovt_duration_sec")
        val SHOW_EVIDENCE_LEVEL = booleanPreferencesKey("show_evidence_level")
        val VOWEL_IPA_PREF = stringPreferencesKey("vowel_ipa_pref")
        val VOWEL_MOD_ENABLED = booleanPreferencesKey("vowel_mod_enabled")
        val PASSAGGIO_ZONES = stringPreferencesKey("passaggio_zones")
        val AUTO_DEMO_FIRST_REP = booleanPreferencesKey("auto_demo_first_rep")
        val SATB_VOICE_WEIGHTS = stringPreferencesKey("satb_voice_weights")
    }

    val settingsFlow: Flow<StoredSettings> = context.dataStore.data.map { prefs ->
        val defaultLows = ChoralCatalog.defaultVoices.map { it.loFull }
        val defaultHighs = ChoralCatalog.defaultVoices.map { it.hiFull }

        val lows = prefs[Keys.VOICE_LOWS]?.split(",")?.mapNotNull { it.toIntOrNull() }
            ?.takeIf { it.size == 4 }
            ?.mapIndexed { _, v -> v.coerceIn(NoteHelper.MIN_MIDI, 83) }
            ?: defaultLows

        val highs = prefs[Keys.VOICE_HIGHS]?.split(",")?.mapNotNull { it.toIntOrNull() }
            ?.takeIf { it.size == 4 }
            ?.mapIndexed { i, v -> v.coerceIn(lows[i] + 1, 88) }
            ?: defaultHighs

        val satb = prefs[Keys.SATB_MASK]?.split(",")?.map { it == "1" }
            ?.takeIf { it.size == 4 && it.any { enabled -> enabled } }
            ?: listOf(true, true, true, true)

        val parsedPassaggios = prefs[Keys.PASSAGGIO_ZONES]?.split(",")?.mapNotNull { chunk ->
            val parts = chunk.split(":")
            if (parts.size != 2) return@mapNotNull null
            val p1 = parts[0].toIntOrNull()?.coerceIn(48, 80) ?: return@mapNotNull null
            val p2 = parts[1].toIntOrNull()?.coerceIn(p1 + 1, 84) ?: return@mapNotNull null
            com.example.model.PassaggioZone(p1, p2)
        }?.takeIf { it.size == 4 } ?: ChoralCatalog.defaultPassaggioZones

        val parsedWeights = prefs[Keys.SATB_VOICE_WEIGHTS]?.split(",")?.mapNotNull {
            it.toFloatOrNull()?.coerceIn(0.25f, 1.35f)
        }?.takeIf { it.size == 4 } ?: listOf(1.0f, 1.0f, 1.0f, 1.0f)

        val satbChord = prefs[Keys.SATB_CHORD_MODE] ?: false
        val focus = prefs[Keys.DIRECTOR_FOCUS]?.let { DirectorFocus.fromKey(it) }
            ?: if (satbChord) DirectorFocus.CHORD else DirectorFocus.ALL
        val parsedRole = UserRole.fromKey(prefs[Keys.ROLE])
        val parsedIpa = com.example.model.VowelIpaPreference.entries.firstOrNull {
            it.key == prefs[Keys.VOWEL_IPA_PREF]
        } ?: com.example.model.VowelIpaPreference.PURE_ES

        StoredSettings(
            role = parsedRole,
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME]),
            noteNotation = NoteNotation.fromKey(prefs[Keys.NOTATION]),
            timbre = TimbreType.fromKey(prefs[Keys.TIMBRE]),
            ambience = AmbienceType.fromKey(prefs[Keys.AMBIENCE]),
            tuningSystem = TuningSystem.fromKey(prefs[Keys.TUNING_SYSTEM]),
            a4Hz = prefs[Keys.A4_HZ]?.coerceIn(415, 446) ?: 440,
            bpm = prefs[Keys.BPM]?.coerceIn(56, 152) ?: 92,
            exerciseIndex = (prefs[Keys.EXERCISE_INDEX] ?: 0).coerceAtLeast(0),
            stepSemitones = prefs[Keys.STEP_SEMITONES]?.takeIf { it == 1 || it == 2 } ?: 1,
            sweepDirection = SweepDirection.fromKey(prefs[Keys.SWEEP_DIR]),
            guideVoiceMode = GuideVoiceMode.fromKey(prefs[Keys.GUIDE_MODE]),
            bridgeEnabled = prefs[Keys.BRIDGE] ?: false,
            cadenceEnabled = prefs[Keys.CADENCE] ?: true,
            manualJumpAlert = prefs[Keys.MANUAL_ALERT] ?: true,
            hapticEnabled = prefs[Keys.HAPTIC] ?: true,
            accompanimentEnabled = prefs[Keys.ACCOMPANIMENT] ?: true,
            guideMix = prefs[Keys.GUIDE_MIX]?.coerceIn(0.15f, 0.95f) ?: 0.60f,
            satbChordMode = satbChord,
            directorFocus = focus,
            welcomeChimeEnabled = prefs[Keys.WELCOME_CHIME_ENABLED] ?: true,
            lastWelcomeChimeMs = prefs[Keys.LAST_WELCOME_CHIME_MS] ?: 0L,
            welcomeIntroRev = prefs[Keys.WELCOME_INTRO_REV] ?: 0,
            wideStereoChoir = prefs[Keys.WIDE_STEREO_CHOIR] ?: true,
            portamentoEnabled = prefs[Keys.PORTAMENTO_ENABLED] ?: true,
            breathPulseEnabled = prefs[Keys.BREATH_PULSE_ENABLED] ?: true,
            backgroundPlaybackEnabled = prefs[Keys.BG_PLAYBACK] ?: false,
            showPiano = prefs[Keys.SHOW_PIANO] ?: false,
            showSatb = prefs[Keys.SHOW_SATB] ?: false,
            showControls = prefs[Keys.SHOW_CONTROLS] ?: false,
            pedagogyOpen = prefs[Keys.PEDAGOGY_OPEN] ?: false,
            satbEnabled = satb,
            voiceLowBounds = lows,
            voiceHighBounds = highs,
            customSoundFontName = prefs[Keys.CUSTOM_SF2_NAME]?.takeIf { it.isNotBlank() },
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false,
            bluetoothSpeakerMode = prefs[Keys.BT_SPEAKER_MODE] ?: false,
            monoSpeakerOutput = prefs[Keys.MONO_SPEAKER_OUTPUT] ?: false,
            bluetoothLatencyMs = prefs[Keys.BT_LATENCY_MS]?.coerceIn(0, 450) ?: 180,
            directorStepPauseEnabled = prefs[Keys.DIRECTOR_STEP_PAUSE] ?: (parsedRole == UserRole.DIRECTOR),
            breathInhaleBeats = prefs[Keys.BREATH_INHALE_BEATS]?.coerceIn(2, 8) ?: 4,
            breathHoldBeats = prefs[Keys.BREATH_HOLD_BEATS]?.coerceIn(0, 8) ?: 2,
            breathExhaleBeats = prefs[Keys.BREATH_EXHALE_BEATS]?.coerceIn(4, 24) ?: 4,
            breathRestBeats = prefs[Keys.BREATH_REST_BEATS]?.coerceIn(1, 4) ?: 2,
            breathContinuousMode = prefs[Keys.BREATH_CONTINUOUS_MODE] ?: false,
            breathCompletedCycles = (prefs[Keys.BREATH_COMPLETED_CYCLES] ?: 0).coerceAtLeast(0),
            directorSessionNote = prefs[Keys.DIRECTOR_SESSION_NOTE] ?: "",
            tunerToleranceCents = prefs[Keys.TUNER_TOLERANCE_CENTS]?.coerceIn(5, 50) ?: 15,
            tunerShowAfterPhrase = prefs[Keys.TUNER_SHOW_AFTER_PHRASE] ?: false,
            sovtDurationSec = prefs[Keys.SOVT_DURATION_SEC]?.coerceIn(30, 180) ?: 75,
            showEvidenceLevel = prefs[Keys.SHOW_EVIDENCE_LEVEL] ?: false,
            vowelIpaPreference = parsedIpa,
            vowelModificationEnabled = prefs[Keys.VOWEL_MOD_ENABLED] ?: true,
            passaggioZones = parsedPassaggios,
            autoDemoFirstRep = prefs[Keys.AUTO_DEMO_FIRST_REP] ?: false,
            satbVoiceWeights = parsedWeights
        )
    }

    suspend fun saveSettings(settings: StoredSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ROLE] = settings.role.key
            prefs[Keys.THEME] = settings.themeMode.key
            prefs[Keys.NOTATION] = settings.noteNotation.key
            prefs[Keys.TIMBRE] = settings.timbre.key
            prefs[Keys.AMBIENCE] = settings.ambience.key
            prefs[Keys.TUNING_SYSTEM] = settings.tuningSystem.key
            prefs[Keys.A4_HZ] = settings.a4Hz
            prefs[Keys.BPM] = settings.bpm
            prefs[Keys.EXERCISE_INDEX] = settings.exerciseIndex
            prefs[Keys.STEP_SEMITONES] = settings.stepSemitones
            prefs[Keys.SWEEP_DIR] = settings.sweepDirection.key
            prefs[Keys.GUIDE_MODE] = settings.guideVoiceMode.key
            prefs[Keys.BRIDGE] = settings.bridgeEnabled
            prefs[Keys.CADENCE] = settings.cadenceEnabled
            prefs[Keys.MANUAL_ALERT] = settings.manualJumpAlert
            prefs[Keys.HAPTIC] = settings.hapticEnabled
            prefs[Keys.ACCOMPANIMENT] = settings.accompanimentEnabled
            prefs[Keys.GUIDE_MIX] = settings.guideMix
            prefs[Keys.SATB_CHORD_MODE] = settings.satbChordMode
            prefs[Keys.DIRECTOR_FOCUS] = settings.directorFocus.key
            prefs[Keys.WELCOME_CHIME_ENABLED] = settings.welcomeChimeEnabled
            prefs[Keys.LAST_WELCOME_CHIME_MS] = settings.lastWelcomeChimeMs
            prefs[Keys.WELCOME_INTRO_REV] = settings.welcomeIntroRev
            prefs[Keys.WIDE_STEREO_CHOIR] = settings.wideStereoChoir
            prefs[Keys.PORTAMENTO_ENABLED] = settings.portamentoEnabled
            prefs[Keys.BREATH_PULSE_ENABLED] = settings.breathPulseEnabled
            prefs[Keys.BG_PLAYBACK] = settings.backgroundPlaybackEnabled
            prefs[Keys.SHOW_PIANO] = settings.showPiano
            prefs[Keys.SHOW_SATB] = settings.showSatb
            prefs[Keys.SHOW_CONTROLS] = settings.showControls
            prefs[Keys.PEDAGOGY_OPEN] = settings.pedagogyOpen
            prefs[Keys.SATB_MASK] = settings.satbEnabled.joinToString(",") { if (it) "1" else "0" }
            prefs[Keys.VOICE_LOWS] = settings.voiceLowBounds.joinToString(",")
            prefs[Keys.VOICE_HIGHS] = settings.voiceHighBounds.joinToString(",")
            if (settings.customSoundFontName != null) {
                prefs[Keys.CUSTOM_SF2_NAME] = settings.customSoundFontName
            } else {
                prefs.remove(Keys.CUSTOM_SF2_NAME)
            }
            prefs[Keys.ONBOARDING_DONE] = settings.onboardingCompleted
            prefs[Keys.BT_SPEAKER_MODE] = settings.bluetoothSpeakerMode
            prefs[Keys.MONO_SPEAKER_OUTPUT] = settings.monoSpeakerOutput
            prefs[Keys.BT_LATENCY_MS] = settings.bluetoothLatencyMs
            prefs[Keys.DIRECTOR_STEP_PAUSE] = settings.directorStepPauseEnabled
            prefs[Keys.BREATH_INHALE_BEATS] = settings.breathInhaleBeats
            prefs[Keys.BREATH_HOLD_BEATS] = settings.breathHoldBeats
            prefs[Keys.BREATH_EXHALE_BEATS] = settings.breathExhaleBeats
            prefs[Keys.BREATH_REST_BEATS] = settings.breathRestBeats
            prefs[Keys.BREATH_CONTINUOUS_MODE] = settings.breathContinuousMode
            prefs[Keys.BREATH_COMPLETED_CYCLES] = settings.breathCompletedCycles
            prefs[Keys.DIRECTOR_SESSION_NOTE] = settings.directorSessionNote
            prefs[Keys.TUNER_TOLERANCE_CENTS] = settings.tunerToleranceCents
            prefs[Keys.TUNER_SHOW_AFTER_PHRASE] = settings.tunerShowAfterPhrase
            prefs[Keys.SOVT_DURATION_SEC] = settings.sovtDurationSec
            prefs[Keys.SHOW_EVIDENCE_LEVEL] = settings.showEvidenceLevel
            prefs[Keys.VOWEL_IPA_PREF] = settings.vowelIpaPreference.key
            prefs[Keys.VOWEL_MOD_ENABLED] = settings.vowelModificationEnabled
            prefs[Keys.PASSAGGIO_ZONES] = settings.passaggioZones.joinToString(",") {
                "${it.firstPassaggioMidi}:${it.secondPassaggioMidi}"
            }
            prefs[Keys.AUTO_DEMO_FIRST_REP] = settings.autoDemoFirstRep
            prefs[Keys.SATB_VOICE_WEIGHTS] = settings.satbVoiceWeights.joinToString(",")
        }
    }

    suspend fun recordWelcomeChimePlayed(timestampMs: Long, introRev: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_WELCOME_CHIME_MS] = timestampMs
            prefs[Keys.WELCOME_INTRO_REV] = introRev
        }
    }
}
