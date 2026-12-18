package com.example.widget

import android.content.Context
import android.content.res.Configuration
import com.example.data.PreferencesRepository
import com.example.data.StoredSettings
import com.example.model.AmbienceType
import com.example.model.NoteHelper
import com.example.model.NoteNotation
import com.example.model.ThemeMode
import com.example.model.TimbreType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

data class PianoWidgetSettings(
    val a4Hz: Int = 440,
    val notation: NoteNotation = NoteNotation.LATIN,
    val timbre: TimbreType = TimbreType.PIANO,
    val ambience: AmbienceType = AmbienceType.ROOM,
    val monoSpeakerOutput: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.AUTO,
    val hapticEnabled: Boolean = true
)

data class PianoWidgetSnapshot(
    val octave: Int = PianoWidgetHelper.DEFAULT_OCTAVE,
    val lastMidi: Int? = null,
    val holdEnabled: Boolean = false,
    val isSustaining: Boolean = false,
    val activeHighlightMidi: Int? = null,
    val settings: PianoWidgetSettings = PianoWidgetSettings()
)

object PianoWidgetHelper {
    const val MIN_OCTAVE = 2 // C2 = MIDI 36
    const val MAX_OCTAVE = 5 // C5 = MIDI 72 .. B5 = MIDI 83
    const val DEFAULT_OCTAVE = 4 // C4 = MIDI 60 .. B4 = MIDI 71
    const val CONCERT_A4_MIDI = 69

    val WHITE_SEMITONES = intArrayOf(0, 2, 4, 5, 7, 9, 11)
    val BLACK_SEMITONES = intArrayOf(1, 3, 6, 8, 10)

    fun clampOctave(octave: Int): Int = octave.coerceIn(MIN_OCTAVE, MAX_OCTAVE)

    fun midiForKey(octave: Int, semitone: Int): Int {
        val safeOctave = clampOctave(octave)
        val safeSemitone = semitone.coerceIn(0, 11)
        return (safeOctave + 1) * 12 + safeSemitone
    }

    fun whiteKeyLabel(octave: Int, semitone: Int, notation: NoteNotation): String {
        val midi = midiForKey(octave, semitone)
        return if (semitone == 0) {
            NoteHelper.noteName(midi, notation)
        } else {
            NoteHelper.pitchClassName(midi, notation)
        }
    }

    fun blackKeyLabel(octave: Int, semitone: Int, notation: NoteNotation): String {
        val midi = midiForKey(octave, semitone)
        return NoteHelper.pitchClassName(midi, notation)
    }

    fun formatFrequency(midi: Int, a4Hz: Int): String {
        val hz = NoteHelper.frequencyHz(midi, a4Hz)
        val rounded = hz.roundToInt()
        return if (abs(hz - rounded) < 0.05f) {
            rounded.toString()
        } else {
            String.format(Locale.US, "%.1f", hz)
        }
    }

    fun resolveIsDark(context: Context, mode: ThemeMode): Boolean = when (mode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.AUTO -> (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
    }

    fun fromStoredSettings(stored: StoredSettings): PianoWidgetSettings = PianoWidgetSettings(
        a4Hz = stored.a4Hz.coerceIn(415, 446),
        notation = stored.noteNotation,
        timbre = stored.timbre,
        ambience = stored.ambience,
        monoSpeakerOutput = stored.monoSpeakerOutput,
        themeMode = stored.themeMode,
        hapticEnabled = stored.hapticEnabled
    )
}

/**
 * Lightweight SharedPreferences cache for instant widget rendering combined with
 * process-scoped transient playback flags so a process restart never leaves a
 * stale "sustaining" state on the home screen.
 */
object PianoWidgetStateStore {
    private const val PREFS_NAME = "vocalcor_piano_widget_state"
    private const val KEY_OCTAVE = "octave"
    private const val KEY_LAST_MIDI = "last_midi"
    private const val KEY_HOLD_ENABLED = "hold_enabled"
    private const val KEY_SYNCED = "settings_synced"
    private const val KEY_A4_HZ = "a4_hz"
    private const val KEY_NOTATION = "notation"
    private const val KEY_TIMBRE = "timbre"
    private const val KEY_AMBIENCE = "ambience"
    private const val KEY_MONO = "mono"
    private const val KEY_THEME = "theme"
    private const val KEY_HAPTIC = "haptic"

    @Volatile
    private var isSustaining: Boolean = false

    @Volatile
    private var activeHighlightMidi: Int? = null

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun read(context: Context): PianoWidgetSnapshot {
        val p = prefs(context)
        val rawLast = p.getInt(KEY_LAST_MIDI, -1)
        val settings = readSettings(context)
        return PianoWidgetSnapshot(
            octave = PianoWidgetHelper.clampOctave(p.getInt(KEY_OCTAVE, PianoWidgetHelper.DEFAULT_OCTAVE)),
            lastMidi = rawLast.takeIf { it in NoteHelper.MIN_MIDI..NoteHelper.MAX_MIDI },
            holdEnabled = p.getBoolean(KEY_HOLD_ENABLED, false),
            isSustaining = isSustaining,
            activeHighlightMidi = activeHighlightMidi,
            settings = settings
        )
    }

    fun readSettings(context: Context): PianoWidgetSettings {
        val p = prefs(context)
        return PianoWidgetSettings(
            a4Hz = p.getInt(KEY_A4_HZ, 440).coerceIn(415, 446),
            notation = NoteNotation.fromKey(p.getString(KEY_NOTATION, null)),
            timbre = TimbreType.fromKey(p.getString(KEY_TIMBRE, null)),
            ambience = AmbienceType.fromKey(p.getString(KEY_AMBIENCE, null)),
            monoSpeakerOutput = p.getBoolean(KEY_MONO, false),
            themeMode = ThemeMode.fromKey(p.getString(KEY_THEME, null)),
            hapticEnabled = p.getBoolean(KEY_HAPTIC, true)
        )
    }

    fun saveOctave(context: Context, octave: Int): PianoWidgetSnapshot {
        val clamped = PianoWidgetHelper.clampOctave(octave)
        prefs(context).edit().putInt(KEY_OCTAVE, clamped).apply()
        return read(context)
    }

    fun saveHoldEnabled(context: Context, enabled: Boolean): PianoWidgetSnapshot {
        prefs(context).edit().putBoolean(KEY_HOLD_ENABLED, enabled).apply()
        return read(context)
    }

    fun saveLastMidi(context: Context, midi: Int): PianoWidgetSnapshot {
        val clamped = midi.coerceIn(NoteHelper.MIN_MIDI, NoteHelper.MAX_MIDI)
        prefs(context).edit().putInt(KEY_LAST_MIDI, clamped).apply()
        return read(context)
    }

    fun setTransientPlayback(sustaining: Boolean, highlightMidi: Int?) {
        isSustaining = sustaining
        activeHighlightMidi = highlightMidi
    }

    fun currentHighlightMidi(): Int? = activeHighlightMidi

    fun isCurrentlySustaining(): Boolean = isSustaining

    fun syncFromStoredSettings(context: Context, stored: StoredSettings): Boolean {
        val incoming = PianoWidgetHelper.fromStoredSettings(stored)
        val p = prefs(context)
        val alreadySynced = p.getBoolean(KEY_SYNCED, false)
        if (alreadySynced && readSettings(context) == incoming) {
            return false
        }
        p.edit()
            .putBoolean(KEY_SYNCED, true)
            .putInt(KEY_A4_HZ, incoming.a4Hz)
            .putString(KEY_NOTATION, incoming.notation.key)
            .putString(KEY_TIMBRE, incoming.timbre.key)
            .putString(KEY_AMBIENCE, incoming.ambience.key)
            .putBoolean(KEY_MONO, incoming.monoSpeakerOutput)
            .putString(KEY_THEME, incoming.themeMode.key)
            .putBoolean(KEY_HAPTIC, incoming.hapticEnabled)
            .apply()
        return true
    }

    fun isSettingsSynced(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SYNCED, false)

    suspend fun ensureSettingsLoaded(context: Context): PianoWidgetSettings {
        val appContext = context.applicationContext
        val p = prefs(appContext)
        if (p.getBoolean(KEY_SYNCED, false)) {
            return readSettings(appContext)
        }
        val stored = withTimeoutOrNull(800L) {
            runCatching { PreferencesRepository(appContext).settingsFlow.first() }.getOrNull()
        }
        if (stored != null) {
            syncFromStoredSettings(appContext, stored)
        }
        return readSettings(appContext)
    }
}
