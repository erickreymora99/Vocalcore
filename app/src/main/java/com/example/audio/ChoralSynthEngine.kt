package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.net.Uri
import android.os.Process
import com.example.model.AmbienceType
import com.example.model.TimbreType
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Polyphonic VST-grade Acoustic Choral & Physical Modeling PCM Synthesizer.
 *
 * Includes:
 * - Physical Piano: string inharmonicity (register-calibrated B), 3 coupled strings,
 *   felt hammer + spruce soundboard attack transient, pitch-dependent string decay.
 * - Articulated 6-Singer Choir: staggered singer entrances, nasal/fricative/trill consonant-to-vowel
 *   formant glides, 5-formant vocal tract filter bank (F1-F5), chest warmth, and HPF breath air (>1.8 kHz).
 * - Choral Pipe Organ (8'+4'+2⅔'+16' principal & flute drawbars with subtle pipe chiff).
 * - Warm Tine Electric Piano (Rhodes tine ping + warm bell body).
 * - Optional SoundFont2 (.sf2) playback engine with smooth fallback to native DSP.
 * - 8-Channel Householder FDN Stereo Reverb (Seco / Estudio / Sala / Catedral) + soft ceiling limiter.
 */
class ChoralSynthEngine {

    private companion object {
        const val TABLE_SIZE = 2048
        const val TABLE_MASK = TABLE_SIZE - 1
        const val BUFFER_FRAMES = 1024
        const val CONTROL_BLOCK = 32
        const val MAX_VOICES = 40
        const val TWO_PI = 2.0 * PI
        const val MASTER_GAIN = 0.56f

        // 6 virtual choristers across stereo choral arc (-13¢ to +13¢)
        val CHOIR_DETUNE = doubleArrayOf(0.99252, 0.99596, 0.99884, 1.00144, 1.00434, 1.00754)
        val CHOIR_PAN_L = floatArrayOf(0.88f, 0.78f, 0.66f, 0.54f, 0.42f, 0.30f)
        val CHOIR_PAN_R = floatArrayOf(0.30f, 0.42f, 0.54f, 0.66f, 0.78f, 0.88f)
        val CHOIR_VIB_HZ = doubleArrayOf(4.32, 4.78, 5.18, 5.56, 5.92, 6.26)
        val CHOIR_INIT_LFO = doubleArrayOf(0.0, 1.04, 2.09, 3.14, 4.19, 5.23)
        val CHOIR_INIT_PHASE = doubleArrayOf(0.0, 311.0, 677.0, 1021.0, 1381.0, 1747.0)
        // Micro-staggered singer attack offsets (in seconds) for organic ensemble bloom
        val CHOIR_STAGGER_SEC = doubleArrayOf(0.000, 0.014, 0.006, 0.019, 0.009, 0.024)
    }

    private enum class VowelFormant(
        val f1Hz: Double, val q1: Double, val g1: Float,
        val f2Hz: Double, val q2: Double, val g2: Float,
        val f3Hz: Double, val q3: Double, val g3: Float,
        val f4Hz: Double, val q4: Double, val g4: Float,
        val f5Hz: Double, val q5: Double, val g5: Float,
        val breathAmount: Float,
        val flutterHz: Double = 0.0,
        val consonantPrefix: PrefixType = PrefixType.NONE
    ) {
        AA(710.0, 5.2, 0.74f, 1140.0, 6.0, 0.44f, 2650.0, 7.5, 0.14f, 3420.0, 8.2, 0.06f, 4350.0, 8.5, 0.025f, 0.030f),
        EE(395.0, 5.2, 0.72f, 1880.0, 6.2, 0.38f, 2580.0, 7.4, 0.14f, 3440.0, 8.2, 0.055f, 4350.0, 8.5, 0.022f, 0.030f),
        OO(425.0, 5.4, 0.78f, 785.0, 6.2, 0.34f, 2520.0, 7.4, 0.11f, 3360.0, 8.0, 0.045f, 4250.0, 8.5, 0.020f, 0.028f),
        UU(315.0, 5.6, 0.82f, 835.0, 6.4, 0.28f, 2460.0, 7.4, 0.09f, 3300.0, 8.2, 0.040f, 4200.0, 8.6, 0.018f, 0.036f),
        II(295.0, 5.4, 0.70f, 2060.0, 6.4, 0.36f, 2820.0, 7.6, 0.14f, 3550.0, 8.4, 0.060f, 4450.0, 8.6, 0.025f, 0.032f),
        NASAL(280.0, 5.0, 0.72f, 1180.0, 5.6, 0.22f, 2480.0, 7.2, 0.08f, 3260.0, 8.0, 0.030f, 4150.0, 8.5, 0.015f, 0.022f),
        MMM(260.0, 5.0, 0.74f, 1080.0, 5.6, 0.20f, 2400.0, 7.2, 0.07f, 3220.0, 8.0, 0.025f, 4100.0, 8.5, 0.012f, 0.020f, consonantPrefix = PrefixType.NASAL),
        VVV(305.0, 5.4, 0.74f, 920.0, 6.0, 0.24f, 2420.0, 7.2, 0.08f, 3250.0, 8.0, 0.030f, 4120.0, 8.5, 0.015f, 0.056f, consonantPrefix = PrefixType.FRICATIVE_V),
        ZZZ(325.0, 5.4, 0.72f, 1480.0, 6.2, 0.26f, 2600.0, 7.4, 0.10f, 3360.0, 8.2, 0.045f, 4250.0, 8.5, 0.022f, 0.064f, consonantPrefix = PrefixType.FRICATIVE_Z),
        MING(415.0, 5.2, 0.76f, 820.0, 6.0, 0.34f, 2540.0, 7.4, 0.11f, 3360.0, 8.0, 0.045f, 4260.0, 8.5, 0.020f, 0.028f, consonantPrefix = PrefixType.NASAL),
        NGA(690.0, 5.2, 0.74f, 1180.0, 6.0, 0.42f, 2620.0, 7.4, 0.13f, 3390.0, 8.2, 0.055f, 4320.0, 8.5, 0.024f, 0.030f, consonantPrefix = PrefixType.NASAL),
        VI(295.0, 5.4, 0.70f, 2060.0, 6.4, 0.36f, 2820.0, 7.6, 0.14f, 3550.0, 8.4, 0.060f, 4450.0, 8.6, 0.025f, 0.032f, consonantPrefix = PrefixType.FRICATIVE_V),
        VA(710.0, 5.2, 0.74f, 1140.0, 6.0, 0.44f, 2650.0, 7.5, 0.14f, 3420.0, 8.2, 0.060f, 4350.0, 8.5, 0.025f, 0.030f, consonantPrefix = PrefixType.FRICATIVE_V),
        ZA(710.0, 5.2, 0.74f, 1140.0, 6.0, 0.44f, 2650.0, 7.5, 0.14f, 3420.0, 8.2, 0.060f, 4350.0, 8.5, 0.025f, 0.048f, consonantPrefix = PrefixType.FRICATIVE_Z),
        HA(710.0, 5.2, 0.74f, 1140.0, 6.0, 0.44f, 2650.0, 7.5, 0.14f, 3420.0, 8.2, 0.060f, 4350.0, 8.5, 0.025f, 0.038f, consonantPrefix = PrefixType.BREATH_H),
        NU(315.0, 5.6, 0.82f, 835.0, 6.4, 0.28f, 2460.0, 7.4, 0.09f, 3300.0, 8.2, 0.040f, 4200.0, 8.6, 0.018f, 0.034f, consonantPrefix = PrefixType.NASAL),
        MU(315.0, 5.6, 0.82f, 835.0, 6.4, 0.28f, 2460.0, 7.4, 0.09f, 3300.0, 8.2, 0.040f, 4200.0, 8.6, 0.018f, 0.034f, consonantPrefix = PrefixType.NASAL),
        TRILL(320.0, 5.0, 0.72f, 1110.0, 5.6, 0.24f, 2500.0, 7.2, 0.08f, 3260.0, 8.0, 0.030f, 4150.0, 8.5, 0.015f, 0.046f, flutterHz = 22.0)
    }

    private enum class PrefixType { NONE, NASAL, FRICATIVE_V, FRICATIVE_Z, BREATH_H }

    private class BiquadBandpass(sampleRate: Int, freqHz: Double, q: Double) {
        val b0: Float
        val a1: Float
        val a2: Float

        init {
            val clampedFreq = freqHz.coerceIn(80.0, sampleRate * 0.44)
            val w0 = TWO_PI * clampedFreq / sampleRate
            val alpha = sin(w0) / (2.0 * q)
            val a0 = 1.0 + alpha
            b0 = (alpha / a0).toFloat()
            a1 = ((-2.0 * cos(w0)) / a0).toFloat()
            a2 = ((1.0 - alpha) / a0).toFloat()
        }
    }

    private class FormantFilterBank(sampleRate: Int, formant: VowelFormant, registerScale: Double) {
        val f1 = BiquadBandpass(sampleRate, formant.f1Hz * registerScale, formant.q1)
        val f2 = BiquadBandpass(sampleRate, formant.f2Hz * registerScale, formant.q2)
        val f3 = BiquadBandpass(sampleRate, formant.f3Hz * (0.96 + 0.04 * registerScale), formant.q3)
        val f4 = BiquadBandpass(sampleRate, formant.f4Hz * (0.97 + 0.03 * registerScale), formant.q4)
        val f5 = BiquadBandpass(sampleRate, formant.f5Hz * (0.98 + 0.02 * registerScale), formant.q5)
        val g1 = formant.g1
        val g2 = formant.g2
        val g3 = formant.g3
        val g4 = formant.g4
        val g5 = formant.g5
        val breathAmount = formant.breathAmount
        val flutterHz = formant.flutterHz
        val prefix = formant.consonantPrefix
    }

    private sealed interface SynthEvent {
        data class AddVoice(val voice: ActiveVoice) : SynthEvent
        data class NoteOff(val keyId: String) : SynthEvent
        data object CancelPendingSequence : SynthEvent
        data object StopSequence : SynthEvent
        data object ReleaseAll : SynthEvent
    }

    private class ActiveVoice(
        val keyId: String?,
        val isSequence: Boolean,
        val midi: Int,
        val freqHz: Double,
        val glideFromFreqHz: Double,
        val glideDurationSamples: Long,
        val customReleaseSamples: Double,
        val isBreathPulse: Boolean,
        val isFricativeNoise: Boolean,
        val isShFricative: Boolean,
        val isMetronomeClick: Boolean,
        val isWithAirCue: Boolean,
        val timbre: TimbreType,
        val isPad: Boolean,
        val pianoZone: Int,
        val pianoInharmonicity: Double,
        val pianoDecaySamples: Double,
        val formant: VowelFormant,
        val isHighRegister: Boolean,
        val panGainL: Float,
        val panGainR: Float,
        val startSample: Long,
        val durationSamples: Long,
        val peakGain: Float,
        val sf2Zone: Sf2SoundFontLoader.Sf2Zone?,
        val sf2PhaseStep: Double,
        initialPhase: Double
    ) {
        var releaseStartSample: Long = -1L
        // Coupled strings / partials / tine / organ drawbars
        var phase1: Double = initialPhase
        var phase2: Double = (initialPhase + 1.37) % TABLE_SIZE
        var phase3: Double = (initialPhase + 2.91) % TABLE_SIZE
        var tinePhase: Double = 0.0
        var knockPhase: Double = 0.0
        var sf2Pos: Double = 0.0
        var sf2Finished: Boolean = false

        // 6-singer choir phases
        val choirPhases = DoubleArray(6) { (initialPhase + CHOIR_INIT_PHASE[it]) % TABLE_SIZE }
        val choirLfoPhases = DoubleArray(6) { CHOIR_INIT_LFO[it] }
        var flutterPhase: Double = 0.0

        // Filters & state
        var lpState: Float = 0.0f
        var breathHpState: Float = 0.0f
        var f1z1: Float = 0f; var f1z2: Float = 0f
        var f2z1: Float = 0f; var f2z2: Float = 0f
        var f3z1: Float = 0f; var f3z2: Float = 0f
        var f4z1: Float = 0f; var f4z2: Float = 0f
        var f5z1: Float = 0f; var f5z2: Float = 0f
        var currentGain: Float = 0f
    }

    private val sampleRate: Int = run {
        val native = AudioTrack.getNativeOutputSampleRate(AudioManager.STREAM_MUSIC)
        if (native in 22050..96000) native else 48000
    }

    private val sf2Loader = Sf2SoundFontLoader()

    // Vocal tract filter banks for chest/male vs head/female registers
    private val lowFormantBank: Map<VowelFormant, FormantFilterBank> = VowelFormant.entries.associateWith {
        FormantFilterBank(sampleRate, it, registerScale = 0.91)
    }
    private val highFormantBank: Map<VowelFormant, FormantFilterBank> = VowelFormant.entries.associateWith {
        FormantFilterBank(sampleRate, it, registerScale = 1.06)
    }
    // Resonant sibilant bandpass filters for realistic /s/ and /sh/ breathing cues
    private val fricSFilter1 = BiquadBandpass(sampleRate, 5950.0, 1.9)
    private val fricSFilter2 = BiquadBandpass(sampleRate, 6950.0, 2.2)
    private val fricShFilter1 = BiquadBandpass(sampleRate, 2650.0, 1.8)
    private val fricShFilter2 = BiquadBandpass(sampleRate, 3280.0, 2.1)

    // Physical Piano wavetables (strictly integer harmonics so cycle wrap-around is 100% click-free;
    // realistic string inharmonicity comes from slight phase-step stretch across coupled strings)
    private val pianoZone0 = buildNormalizedTable { p ->
        0.58 * sin(p) + 0.88 * sin(2 * p) + 0.52 * sin(3 * p) +
            0.32 * sin(4 * p) + 0.19 * sin(5 * p) + 0.10 * sin(6 * p) + 0.05 * sin(7 * p)
    }
    private val pianoZone1 = buildNormalizedTable { p ->
        0.84 * sin(p) + 0.74 * sin(2 * p) + 0.40 * sin(3 * p) +
            0.21 * sin(4 * p) + 0.10 * sin(5 * p) + 0.04 * sin(6 * p)
    }
    private val pianoZone2 = buildNormalizedTable { p ->
        1.00 * sin(p) + 0.52 * sin(2 * p) + 0.26 * sin(3 * p) +
            0.12 * sin(4 * p) + 0.05 * sin(5 * p)
    }
    private val pianoZone3 = buildNormalizedTable { p ->
        1.00 * sin(p) + 0.28 * sin(2 * p) + 0.09 * sin(3 * p) + 0.02 * sin(4 * p)
    }

    // Warm Rhodes body wavetables (paired with dynamic tine oscillator during synthesis)
    private val rhodesLowTable = buildNormalizedTable { p ->
        0.92 * sin(p) + 0.48 * sin(2 * p) + 0.11 * sin(3 * p) + 0.03 * sin(4 * p)
    }
    private val rhodesHighTable = buildNormalizedTable { p ->
        1.00 * sin(p) + 0.16 * sin(2 * p) + 0.04 * sin(3 * p)
    }

    // Choral Pipe Organ drawbars on true fundamental pitch: 8' Principal (sin p) + 4' (sin 2p) + 2⅔' Nazard (sin 3p) + 2' (sin 4p)
    private val organLowTable = buildNormalizedTable { p ->
        1.00 * sin(p) + 0.54 * sin(2 * p) + 0.24 * sin(3 * p) + 0.18 * sin(4 * p) + 0.07 * sin(6 * p)
    }
    private val organHighTable = buildNormalizedTable { p ->
        1.00 * sin(p) + 0.40 * sin(2 * p) + 0.14 * sin(3 * p) + 0.09 * sin(4 * p)
    }

    // Natural glottal pulse wavetables for articulated choir
    private val choirLowTable = buildNormalizedTable { p ->
        1.00 * sin(p) + 0.74 * sin(2 * p) + 0.52 * sin(3 * p) + 0.36 * sin(4 * p) +
            0.24 * sin(5 * p) + 0.15 * sin(6 * p) + 0.09 * sin(7 * p) + 0.05 * sin(8 * p) +
            0.03 * sin(9 * p) + 0.02 * sin(10 * p)
    }
    private val choirHighTable = buildNormalizedTable { p ->
        1.00 * sin(p) + 0.58 * sin(2 * p) + 0.35 * sin(3 * p) + 0.21 * sin(4 * p) +
            0.12 * sin(5 * p) + 0.06 * sin(6 * p) + 0.03 * sin(7 * p)
    }

    private val eventQueue = ConcurrentLinkedQueue<SynthEvent>()
    private val activeVoices = ArrayList<ActiveVoice>(MAX_VOICES)

    private val running = AtomicBoolean(false)
    private val totalSamples = AtomicLong(0L)

    @Volatile
    private var ambience: AmbienceType = AmbienceType.ROOM

    @Volatile
    private var wideStereoChoir: Boolean = true

    @Volatile
    private var bluetoothSpeakerMode: Boolean = false

    @Volatile
    private var monoSpeakerMode: Boolean = false

    private var audioThread: Thread? = null
    private var audioTrack: AudioTrack? = null

    // RAM-only self-playback thread state
    private val selfPlayActive = AtomicBoolean(false)
    private var selfPlayThread: Thread? = null
    private var selfPlayTrack: AudioTrack? = null

    // 8-channel Householder FDN Stereo Reverb (prime millisecond delay lengths)
    private val fdnDelaysMs = doubleArrayOf(23.1, 29.7, 37.3, 43.9, 53.3, 67.1, 79.7, 97.3)
    private val fdnSizes = IntArray(8) { ((sampleRate * fdnDelaysMs[it]) / 1000.0).toInt().coerceAtLeast(128) }
    private val fdnBuffers = Array(8) { i -> FloatArray(fdnSizes[i]) }
    private val fdnCursors = IntArray(8)
    private val fdnDamp = FloatArray(8)
    private var rngState: Int = 0x5A17C3

    // --- SoundFont API ---
    fun initSoundFont(context: Context): Sf2SoundFontLoader.LoadResult {
        return sf2Loader.loadBestAvailable(context)
    }

    fun importSoundFont(context: Context, uri: Uri, displayName: String?): Sf2SoundFontLoader.LoadResult {
        return sf2Loader.importFromUri(context, uri, displayName)
    }

    fun clearCustomSoundFont(context: Context): Sf2SoundFontLoader.LoadResult {
        sf2Loader.deleteCustomSoundFont(context)
        return sf2Loader.loadBestAvailable(context)
    }

    fun loadedSoundFontName(): String? = sf2Loader.loadedBankName

    fun loadedSoundFontSummary(): String? = sf2Loader.loadedSummary

    private fun buildNormalizedTable(fn: (Double) -> Double): FloatArray {
        val table = FloatArray(TABLE_SIZE)
        var maxAbs = 0.0
        for (i in 0 until TABLE_SIZE) {
            val phase = TWO_PI * i / TABLE_SIZE
            val v = fn(phase)
            table[i] = v.toFloat()
            val a = abs(v)
            if (a > maxAbs) maxAbs = a
        }
        val scale = if (maxAbs > 1e-6) (0.94 / maxAbs).toFloat() else 1f
        for (i in 0 until TABLE_SIZE) {
            table[i] *= scale
        }
        return table
    }

    private fun formantForSyllable(syllable: String): VowelFormant {
        return when (syllable.trim().uppercase()) {
            "OO", "OH", "NO", "O" -> VowelFormant.OO
            "EE", "E" -> VowelFormant.EE
            "II", "I" -> VowelFormant.II
            "UU", "U" -> VowelFormant.UU
            "NU" -> VowelFormant.NU
            "MU" -> VowelFormant.MU
            "VI" -> VowelFormant.VI
            "VA" -> VowelFormant.VA
            "VVV" -> VowelFormant.VVV
            "ZA" -> VowelFormant.ZA
            "ZZZ" -> VowelFormant.ZZZ
            "HA" -> VowelFormant.HA
            "BRRR", "RRR" -> VowelFormant.TRILL
            "MING" -> VowelFormant.MING
            "NGA" -> VowelFormant.NGA
            "MMM" -> VowelFormant.MMM
            "NG", "MM", "M" -> VowelFormant.NASAL
            else -> VowelFormant.AA
        }
    }

    private fun pianoZoneForFreq(freqHz: Double): Int = when {
        freqHz < 135.0 -> 0
        freqHz < 275.0 -> 1
        freqHz < 540.0 -> 2
        else -> 3
    }

    private fun pianoInharmonicityForMidi(midi: Int): Double {
        // Higher strings have slightly higher inharmonicity B
        val t = ((midi - 36) / 48.0).coerceIn(0.0, 1.0)
        return 0.00018 + t * t * 0.0018
    }

    private fun pianoDecaySamplesForMidi(midi: Int): Double {
        val norm = ((midi - 36) / 48.0).coerceIn(0.0, 1.0)
        val decaySec = 3.2 - norm * 2.35 // 3.2s bass down to 0.85s treble
        return decaySec * sampleRate.toDouble()
    }

    fun setAmbience(newAmbience: AmbienceType) {
        ambience = newAmbience
    }

    fun setWideStereoChoir(enabled: Boolean) {
        wideStereoChoir = enabled
    }

    fun setBluetoothSpeakerMode(enabled: Boolean) {
        bluetoothSpeakerMode = enabled
    }

    fun setMonoSpeakerMode(enabled: Boolean) {
        monoSpeakerMode = enabled
    }

    /**
     * Sub-audible low-level wake-up carrier (~ -50 dBFS) emitted just before count-in beat 1
     * so Bluetooth A2DP speakers open their amplifier/DAC without clipping the first click.
     */
    fun triggerBluetoothWarmup(durationSec: Float = 0.24f) {
        ensureStarted()
        val now = totalSamples.get()
        val dur = (durationSec * sampleRate).toLong().coerceAtLeast(sampleRate / 12L)
        eventQueue.add(
            SynthEvent.AddVoice(
                buildVoice(
                    keyId = null,
                    isSequence = true,
                    midi = 54,
                    freq = 185.0,
                    timbre = TimbreType.RHODES,
                    isPad = true,
                    formant = VowelFormant.OO,
                    isHigh = false,
                    panL = 1f,
                    panR = 1f,
                    startSample = now,
                    durationSamples = dur,
                    peakGain = 0.0032f,
                    zone = null,
                    initPhase = 0.0,
                    customReleaseSamples = 0.04 * sampleRate.toDouble()
                )
            )
        )
    }

    @Synchronized
    fun ensureStarted() {
        if (running.get()) return
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(BUFFER_FRAMES * 4)

            val targetBuf = max(minBuf * 3, BUFFER_FRAMES * 8 * 4)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(targetBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            if (track.state != AudioTrack.STATE_INITIALIZED) {
                track.release()
                return
            }

            for (i in 0 until 8) {
                fdnBuffers[i].fill(0f)
                fdnCursors[i] = 0
                fdnDamp[i] = 0f
            }

            val prime = ShortArray(BUFFER_FRAMES * 4)
            track.write(prime, 0, prime.size, AudioTrack.WRITE_NON_BLOCKING)

            audioTrack = track
            track.play()
            running.set(true)
            audioThread = Thread(::renderLoop, "VocalCor-AudioSynth").apply {
                isDaemon = true
                start()
            }
        } catch (_: Throwable) {
            running.set(false)
        }
    }

    fun playScheduledTone(
        midi: Int,
        delaySec: Float,
        durationSec: Float,
        volume: Float,
        a4Hz: Int,
        timbre: TimbreType,
        isPad: Boolean = false,
        syllable: String = "AA",
        stereoPan: Float = 0f,
        freqHzOverride: Double? = null,
        glideFromFreqHz: Double? = null,
        glideDurationSec: Float = 0f,
        releaseSec: Float = -1f
    ) {
        ensureStarted()
        val now = totalSamples.get()
        val start = now + (delaySec * sampleRate).toLong().coerceAtLeast(0L)
        val dur = (durationSec * sampleRate).toLong().coerceAtLeast(sampleRate / 25L)
        val freq = freqHzOverride ?: (a4Hz * 2.0.pow((midi - 69) / 12.0))
        val glideFrom = glideFromFreqHz ?: freq
        val glideSamples = if (glideFromFreqHz != null && glideDurationSec > 0f) {
            (glideDurationSec * sampleRate).toLong().coerceAtLeast(0L)
        } else 0L
        val customRelSamples = if (releaseSec > 0f) releaseSec.toDouble() * sampleRate.toDouble() else -1.0
        val initPhase = ((midi * 293) % TABLE_SIZE).toDouble()
        val pan = if (monoSpeakerMode) 0f else stereoPan.coerceIn(-0.85f, 0.85f)
        val panL = if (monoSpeakerMode) 1f else sqrt(((1f - pan) * 0.5f).coerceIn(0.05f, 1f)) * 1.414f
        val panR = if (monoSpeakerMode) 1f else sqrt(((1f + pan) * 0.5f).coerceIn(0.05f, 1f)) * 1.414f
        val formant = formantForSyllable(syllable)
        val isHigh = freq >= 230.0

        if (isPad) {
            val padTimbre = TimbreType.RHODES
            val zone = sf2Loader.findZone(padTimbre, midi)
            eventQueue.add(
                SynthEvent.AddVoice(
                    buildVoice(
                        keyId = null,
                        isSequence = true,
                        midi = midi,
                        freq = freq,
                        timbre = padTimbre,
                        isPad = true,
                        formant = formant,
                        isHigh = isHigh,
                        panL = panL,
                        panR = panR,
                        startSample = start,
                        durationSamples = dur,
                        peakGain = volume.coerceIn(0.01f, 0.34f),
                        zone = zone,
                        initPhase = initPhase,
                        glideFromFreq = glideFrom,
                        glideSamples = glideSamples,
                        customReleaseSamples = customRelSamples
                    )
                )
            )
            return
        }

        if (timbre == TimbreType.PIANO_AND_CHOIR) {
            val pianoZone = sf2Loader.findZone(TimbreType.PIANO, midi)
            val choirZone = sf2Loader.findZone(TimbreType.CHOIR_VOICE, midi)
            eventQueue.add(
                SynthEvent.AddVoice(
                    buildVoice(
                        keyId = null,
                        isSequence = true,
                        midi = midi,
                        freq = freq,
                        timbre = TimbreType.PIANO,
                        isPad = false,
                        formant = formant,
                        isHigh = isHigh,
                        panL = panL,
                        panR = panR,
                        startSample = start,
                        durationSamples = dur,
                        peakGain = (volume * 0.62f).coerceIn(0.01f, 0.24f),
                        zone = pianoZone,
                        initPhase = initPhase,
                        glideFromFreq = freq,
                        glideSamples = 0L,
                        customReleaseSamples = customRelSamples
                    )
                )
            )
            eventQueue.add(
                SynthEvent.AddVoice(
                    buildVoice(
                        keyId = null,
                        isSequence = true,
                        midi = midi,
                        freq = freq,
                        timbre = TimbreType.CHOIR_VOICE,
                        isPad = false,
                        formant = formant,
                        isHigh = isHigh,
                        panL = panL,
                        panR = panR,
                        startSample = start,
                        durationSamples = dur,
                        peakGain = (volume * 0.80f).coerceIn(0.01f, 0.30f),
                        zone = choirZone,
                        initPhase = (initPhase + 173.0) % TABLE_SIZE,
                        glideFromFreq = glideFrom,
                        glideSamples = glideSamples,
                        customReleaseSamples = customRelSamples
                    )
                )
            )
        } else {
            val zone = sf2Loader.findZone(timbre, midi)
            eventQueue.add(
                SynthEvent.AddVoice(
                    buildVoice(
                        keyId = null,
                        isSequence = true,
                        midi = midi,
                        freq = freq,
                        timbre = timbre,
                        isPad = false,
                        formant = formant,
                        isHigh = isHigh,
                        panL = panL,
                        panR = panR,
                        startSample = start,
                        durationSamples = dur,
                        peakGain = volume.coerceIn(0.01f, 0.36f),
                        zone = zone,
                        initPhase = initPhase,
                        glideFromFreq = if (timbre == TimbreType.CHOIR_VOICE || timbre == TimbreType.ORGAN) glideFrom else freq,
                        glideSamples = if (timbre == TimbreType.CHOIR_VOICE || timbre == TimbreType.ORGAN) glideSamples else 0L,
                        customReleaseSamples = customRelSamples
                    )
                )
            )
        }
    }

    /**
     * Tactile soft wood cue for Inhale / Hold / Rest beats during guided breathing.
     */
    fun playBreathPhaseTick(delaySec: Float, accent: Boolean = false) {
        ensureStarted()
        val now = totalSamples.get()
        val start = now + (delaySec * sampleRate).toLong().coerceAtLeast(0L)
        val dur = (0.040f * sampleRate).toLong().coerceAtLeast(sampleRate / 60L)
        eventQueue.add(
            SynthEvent.AddVoice(
                buildVoice(
                    keyId = null,
                    isSequence = true,
                    midi = if (accent) 74 else 70,
                    freq = if (accent) 590.0 else 440.0,
                    timbre = TimbreType.RHODES,
                    isPad = true,
                    formant = VowelFormant.HA,
                    isHigh = true,
                    panL = 1f,
                    panR = 1f,
                    startSample = start,
                    durationSamples = dur,
                    peakGain = if (accent) 0.085f else 0.055f,
                    zone = null,
                    initPhase = 0.0,
                    customReleaseSamples = 0.05 * sampleRate.toDouble(),
                    isBreathPulse = true
                )
            )
        )
    }

    /**
     * Real acoustic bandpass-filtered white noise synthesizing clean /s/ (~6.2 kHz) and /ʃ/ (~2.9 kHz)
     * sibilants for Phase 2 breath pacing over phone speakers and Bluetooth PA systems.
     */
    fun playBreathFricative(
        delaySec: Float,
        durationSec: Float,
        isSh: Boolean,
        accent: Boolean = false
    ) {
        ensureStarted()
        val now = totalSamples.get()
        val start = now + (delaySec * sampleRate).toLong().coerceAtLeast(0L)
        val dur = (durationSec * sampleRate).toLong().coerceAtLeast(sampleRate / 20L)
        val gain = when {
            isSh -> 0.48f
            accent -> 0.42f
            else -> 0.34f
        }
        eventQueue.add(
            SynthEvent.AddVoice(
                buildVoice(
                    keyId = null,
                    isSequence = true,
                    midi = 69,
                    freq = if (isSh) 2900.0 else 6400.0,
                    timbre = TimbreType.CHOIR_VOICE,
                    isPad = true,
                    formant = VowelFormant.HA,
                    isHigh = true,
                    panL = 1f,
                    panR = 1f,
                    startSample = start,
                    durationSamples = dur,
                    peakGain = gain,
                    zone = null,
                    initPhase = 0.0,
                    customReleaseSamples = 0.075 * sampleRate.toDouble(),
                    isFricativeNoise = true,
                    isShFricative = isSh
                )
            )
        )
    }

    fun playBreathCue(delaySec: Float, durationSec: Float = 0.085f, accent: Boolean = false) {
        playBreathFricative(delaySec = delaySec, durationSec = durationSec, isSh = accent, accent = accent)
    }

    /**
     * Warm acoustic rosewood/walnut clave metronome for crisp count-in (4 beats) and transitions (2 beats).
     */
    fun playMetronomeClick(delaySec: Float, accent: Boolean = false, withAirCue: Boolean = false) {
        ensureStarted()
        val now = totalSamples.get()
        val start = now + (delaySec * sampleRate).toLong().coerceAtLeast(0L)
        val dur = (0.048f * sampleRate).toLong().coerceAtLeast(sampleRate / 60L)
        eventQueue.add(
            SynthEvent.AddVoice(
                buildVoice(
                    keyId = null,
                    isSequence = true,
                    midi = if (accent) 82 else 77,
                    freq = if (accent) 980.0 else 730.0,
                    timbre = TimbreType.RHODES,
                    isPad = true,
                    formant = VowelFormant.HA,
                    isHigh = true,
                    panL = 1f,
                    panR = 1f,
                    startSample = start,
                    durationSamples = dur,
                    peakGain = if (accent) 0.165f else 0.115f,
                    zone = null,
                    initPhase = 0.0,
                    customReleaseSamples = 0.06 * sampleRate.toDouble(),
                    isBreathPulse = false,
                    isMetronomeClick = true,
                    isWithAirCue = withAirCue
                )
            )
        )
    }

    /**
     * Delicate tuning-fork welcome bloom calibrated to user's A4 Hz.
     * Uses 0.22s startup offset so AudioTrack buffers settle before the chime attack.
     */
    fun playWelcomeChime(a4Hz: Int) {
        ensureStarted()
        val notes = listOf(
            Triple(69, 0.22f, 0.145f), // A4 tuning fork core
            Triple(76, 0.34f, 0.095f), // E5 pure fifth harmonic
            Triple(81, 0.46f, 0.075f)  // A5 crystalline octave overtone
        )
        notes.forEachIndexed { idx, (midi, delay, gain) ->
            val pan = when (idx) {
                0 -> 0f
                1 -> -0.26f
                else -> 0.26f
            }
            playScheduledTone(
                midi = midi,
                delaySec = delay,
                durationSec = 0.85f - idx * 0.10f,
                volume = gain,
                a4Hz = a4Hz,
                timbre = TimbreType.RHODES,
                isPad = idx > 0,
                stereoPan = pan,
                releaseSec = 1.35f
            )
        }
    }

    fun noteOn(
        keyId: String,
        midiNotes: List<Int>,
        a4Hz: Int,
        timbre: TimbreType,
        syllable: String = "AA",
        freqOverridesHz: List<Double>? = null
    ) {
        ensureStarted()
        noteOff(keyId)
        val now = totalSamples.get()
        val gain = (0.22f / sqrt(midiNotes.size.toFloat().coerceAtLeast(1f)))
        val formant = formantForSyllable(syllable)
        midiNotes.forEachIndexed { i, midi ->
            val freq = freqOverridesHz?.getOrNull(i) ?: (a4Hz * 2.0.pow((midi - 69) / 12.0))
            val initPhase = ((midi * 293) % TABLE_SIZE).toDouble()
            val isHigh = freq >= 230.0
            if (timbre == TimbreType.PIANO_AND_CHOIR) {
                eventQueue.add(
                    SynthEvent.AddVoice(
                        buildVoice(
                            keyId = keyId,
                            isSequence = false,
                            midi = midi,
                            freq = freq,
                            timbre = TimbreType.PIANO,
                            isPad = false,
                            formant = formant,
                            isHigh = isHigh,
                            panL = 1f,
                            panR = 1f,
                            startSample = now,
                            durationSamples = -1L,
                            peakGain = gain * 0.62f,
                            zone = sf2Loader.findZone(TimbreType.PIANO, midi),
                            initPhase = initPhase
                        )
                    )
                )
                eventQueue.add(
                    SynthEvent.AddVoice(
                        buildVoice(
                            keyId = keyId,
                            isSequence = false,
                            midi = midi,
                            freq = freq,
                            timbre = TimbreType.CHOIR_VOICE,
                            isPad = false,
                            formant = formant,
                            isHigh = isHigh,
                            panL = 1f,
                            panR = 1f,
                            startSample = now,
                            durationSamples = -1L,
                            peakGain = gain * 0.80f,
                            zone = sf2Loader.findZone(TimbreType.CHOIR_VOICE, midi),
                            initPhase = (initPhase + 173.0) % TABLE_SIZE
                        )
                    )
                )
            } else {
                eventQueue.add(
                    SynthEvent.AddVoice(
                        buildVoice(
                            keyId = keyId,
                            isSequence = false,
                            midi = midi,
                            freq = freq,
                            timbre = timbre,
                            isPad = false,
                            formant = formant,
                            isHigh = isHigh,
                            panL = 1f,
                            panR = 1f,
                            startSample = now,
                            durationSamples = -1L,
                            peakGain = gain,
                            zone = sf2Loader.findZone(timbre, midi),
                            initPhase = initPhase
                        )
                    )
                )
            }
        }
    }

    private fun buildVoice(
        keyId: String?,
        isSequence: Boolean,
        midi: Int,
        freq: Double,
        timbre: TimbreType,
        isPad: Boolean,
        formant: VowelFormant,
        isHigh: Boolean,
        panL: Float,
        panR: Float,
        startSample: Long,
        durationSamples: Long,
        peakGain: Float,
        zone: Sf2SoundFontLoader.Sf2Zone?,
        initPhase: Double,
        glideFromFreq: Double = freq,
        glideSamples: Long = 0L,
        customReleaseSamples: Double = -1.0,
        isBreathPulse: Boolean = false,
        isFricativeNoise: Boolean = false,
        isShFricative: Boolean = false,
        isMetronomeClick: Boolean = false,
        isWithAirCue: Boolean = false
    ): ActiveVoice {
        val sf2Step = if (zone != null) {
            val rootFreq = 440.0 * 2.0.pow((zone.rootMidi - 69) / 12.0)
            val fineScale = 2.0.pow(zone.fineTuneCents / 1200.0)
            (freq / rootFreq) * (zone.sampleRate.toDouble() / sampleRate.toDouble()) * fineScale
        } else {
            0.0
        }

        return ActiveVoice(
            keyId = keyId,
            isSequence = isSequence,
            midi = midi,
            freqHz = freq,
            glideFromFreqHz = glideFromFreq,
            glideDurationSamples = glideSamples,
            customReleaseSamples = customReleaseSamples,
            isBreathPulse = isBreathPulse,
            isFricativeNoise = isFricativeNoise,
            isShFricative = isShFricative,
            isMetronomeClick = isMetronomeClick,
            isWithAirCue = isWithAirCue,
            timbre = timbre,
            isPad = isPad,
            pianoZone = pianoZoneForFreq(freq),
            pianoInharmonicity = pianoInharmonicityForMidi(midi),
            pianoDecaySamples = pianoDecaySamplesForMidi(midi),
            formant = formant,
            isHighRegister = isHigh,
            panGainL = panL,
            panGainR = panR,
            startSample = startSample,
            durationSamples = durationSamples,
            peakGain = peakGain * (zone?.attenuationGain ?: 1f),
            sf2Zone = zone,
            sf2PhaseStep = sf2Step,
            initialPhase = initPhase
        )
    }

    fun noteOff(keyId: String) {
        eventQueue.add(SynthEvent.NoteOff(keyId))
    }

    fun cancelFutureSequenceTones() {
        eventQueue.add(SynthEvent.CancelPendingSequence)
    }

    fun stopSequenceTones() {
        eventQueue.add(SynthEvent.StopSequence)
    }

    fun releaseAll() {
        eventQueue.add(SynthEvent.ReleaseAll)
    }

    fun playCapturedPcm(samples: ShortArray, srcSampleRate: Int, onFinished: () -> Unit) {
        stopCapturedPcm()
        if (samples.isEmpty()) {
            onFinished()
            return
        }
        selfPlayActive.set(true)
        selfPlayThread = Thread({
            var track: AudioTrack? = null
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    srcSampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(2048)

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(srcSampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                if (track.state != AudioTrack.STATE_INITIALIZED) {
                    return@Thread
                }
                selfPlayTrack = track
                track.play()

                var peak = 1
                for (s in samples) {
                    val a = abs(s.toInt())
                    if (a > peak) peak = a
                }
                val boost = (20000f / peak.toFloat()).coerceIn(1.0f, 3.8f)
                val fadeLen = (srcSampleRate * 0.015f).toInt().coerceAtLeast(64)
                val chunk = ShortArray(1024)
                var pos = 0
                while (selfPlayActive.get() && pos < samples.size) {
                    val count = min(chunk.size, samples.size - pos)
                    for (i in 0 until count) {
                        val idx = pos + i
                        val fadeIn = if (idx < fadeLen) idx.toFloat() / fadeLen else 1f
                        val fadeOut = if (idx > samples.size - fadeLen) ((samples.size - idx).toFloat() / fadeLen).coerceAtLeast(0f) else 1f
                        val scaled = (samples[idx] * boost * fadeIn * fadeOut).toInt().coerceIn(-32000, 32000)
                        chunk[i] = scaled.toShort()
                    }
                    val written = track.write(chunk, 0, count, AudioTrack.WRITE_BLOCKING)
                    if (written < 0) break
                    pos += count
                }
                if (selfPlayActive.get()) {
                    Thread.sleep(120)
                }
            } catch (_: Throwable) {
            } finally {
                selfPlayActive.set(false)
                try {
                    track?.pause()
                    track?.flush()
                    track?.release()
                } catch (_: Throwable) {
                }
                if (selfPlayTrack === track) selfPlayTrack = null
                onFinished()
            }
        }, "VocalCor-SelfListen").apply {
            isDaemon = true
            start()
        }
    }

    fun stopCapturedPcm() {
        selfPlayActive.set(false)
        try {
            selfPlayTrack?.pause()
            selfPlayTrack?.flush()
            selfPlayTrack?.release()
        } catch (_: Throwable) {
        }
        selfPlayTrack = null
        selfPlayThread?.interrupt()
        selfPlayThread = null
    }

    @Synchronized
    fun shutdown() {
        stopCapturedPcm()
        running.set(false)
        eventQueue.clear()
        audioThread?.interrupt()
        audioThread = null
        try {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        } catch (_: Throwable) {
        }
        audioTrack = null
    }

    private fun processPendingEvents(nowSample: Long) {
        while (true) {
            when (val ev = eventQueue.poll() ?: break) {
                is SynthEvent.AddVoice -> {
                    if (activeVoices.size >= MAX_VOICES) {
                        val idx = activeVoices.indexOfFirst { it.releaseStartSample >= 0L }.let { if (it >= 0) it else 0 }
                        activeVoices.removeAt(idx)
                    }
                    activeVoices.add(ev.voice)
                }
                is SynthEvent.NoteOff -> {
                    for (i in 0 until activeVoices.size) {
                        val v = activeVoices[i]
                        if (v.keyId == ev.keyId && v.releaseStartSample < 0L) {
                            v.releaseStartSample = nowSample
                        }
                    }
                }
                SynthEvent.CancelPendingSequence -> {
                    for (i in activeVoices.size - 1 downTo 0) {
                        val v = activeVoices[i]
                        if (v.isSequence && v.startSample > nowSample) {
                            activeVoices.removeAt(i)
                        }
                    }
                }
                SynthEvent.StopSequence -> {
                    for (i in activeVoices.size - 1 downTo 0) {
                        val v = activeVoices[i]
                        if (v.isSequence) {
                            if (v.startSample > nowSample) {
                                activeVoices.removeAt(i)
                            } else if (v.releaseStartSample < 0L) {
                                v.releaseStartSample = nowSample
                            }
                        }
                    }
                }
                SynthEvent.ReleaseAll -> {
                    for (i in activeVoices.size - 1 downTo 0) {
                        val v = activeVoices[i]
                        if (v.startSample > nowSample) {
                            activeVoices.removeAt(i)
                        } else if (v.releaseStartSample < 0L) {
                            v.releaseStartSample = nowSample
                        }
                    }
                }
            }
        }
    }

    private fun renderLoop() {
        try {
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
        } catch (_: Throwable) {
        }

        val pcm = ShortArray(BUFFER_FRAMES * 2)
        val mixBufL = FloatArray(BUFFER_FRAMES)
        val mixBufR = FloatArray(BUFFER_FRAMES)
        val choirSteps = DoubleArray(6)
        val choirGains = FloatArray(6)

        val srD = sampleRate.toDouble()
        val attackPianoSamples = 0.0045 * srD
        val attackSustainSamples = 0.042 * srD
        val attackOrganSamples = 0.018 * srD
        val attackChoirSamples = 0.088 * srD
        val melodyReleaseSamples = 0.28 * srD
        val padReleaseSamples = 0.48 * srD
        val fdnOut = FloatArray(8)

        while (running.get()) {
            val baseSample = totalSamples.get()
            processPendingEvents(baseSample)

            mixBufL.fill(0f)
            mixBufR.fill(0f)

            var offset = 0
            while (offset < BUFFER_FRAMES) {
                val blockLen = min(CONTROL_BLOCK, BUFFER_FRAMES - offset)
                val blockSample = baseSample + offset
                val blockMidSample = blockSample + (blockLen / 2)

                var idx = activeVoices.size - 1
                while (idx >= 0) {
                    val v = activeVoices[idx]
                    val blockEndSample = blockSample + blockLen
                    if (blockEndSample <= v.startSample) {
                        idx--
                        continue
                    }

                    if (v.sf2Finished) {
                        activeVoices.removeAt(idx)
                        idx--
                        continue
                    }

                    val autoEnd = if (v.durationSamples > 0L) v.startSample + v.durationSamples else Long.MAX_VALUE
                    if (v.releaseStartSample < 0L && blockMidSample >= autoEnd) {
                        v.releaseStartSample = autoEnd
                    }

                    val voiceReleaseSamples = when {
                        v.customReleaseSamples > 0.0 -> v.customReleaseSamples
                        v.isPad -> padReleaseSamples
                        else -> melodyReleaseSamples
                    }

                    val activeRel = v.releaseStartSample
                    val targetEnv: Double
                    if (activeRel >= 0L) {
                        val relElapsed = (blockEndSample - activeRel).toDouble().coerceAtLeast(0.0)
                        if (relElapsed >= voiceReleaseSamples && v.currentGain < 0.0005f) {
                            activeVoices.removeAt(idx)
                            idx--
                            continue
                        }
                        val baseEnv = envelopeBeforeRelease(
                            v,
                            (activeRel - v.startSample).toDouble().coerceAtLeast(0.0),
                            attackPianoSamples,
                            attackSustainSamples,
                            attackOrganSamples,
                            attackChoirSamples
                        )
                        val relNorm = (relElapsed / voiceReleaseSamples).coerceIn(0.0, 1.0)
                        val smoothDecay = 0.5 * (1.0 + cos(PI * relNorm))
                        targetEnv = baseEnv * smoothDecay
                    } else {
                        val elapsed = (blockEndSample - v.startSample).toDouble().coerceAtLeast(0.0)
                        targetEnv = envelopeBeforeRelease(
                            v,
                            elapsed,
                            attackPianoSamples,
                            attackSustainSamples,
                            attackOrganSamples,
                            attackChoirSamples
                        )
                    }

                    val firstSampleOffset = (v.startSample - blockSample).toInt().coerceAtLeast(0)
                    val activeSamplesInBlock = (blockLen - firstSampleOffset).coerceAtLeast(1)
                    val targetGain = (targetEnv * v.peakGain).toFloat()
                    val gainStep = (targetGain - v.currentGain) / activeSamplesInBlock.toFloat()
                    var gain = v.currentGain

                    val elapsedMid = (blockMidSample - v.startSample).toDouble().coerceAtLeast(0.0)
                    val effFreq = if (v.glideDurationSamples > 0L && elapsedMid < v.glideDurationSamples.toDouble()) {
                        val gt = (elapsedMid / v.glideDurationSamples.toDouble()).coerceIn(0.0, 1.0)
                        val smooth = gt * gt * (3.0 - 2.0 * gt)
                        v.glideFromFreqHz + (v.freqHz - v.glideFromFreqHz) * smooth
                    } else {
                        v.freqHz
                    }

                    // 0. Acoustic woodblock metronome click (4-beat start & 2-beat transition)
                    if (v.isMetronomeClick) {
                        var p1 = v.phase1
                        var p2 = v.phase2
                        var lp = v.lpState
                        var hp = v.breathHpState
                        val step1 = (effFreq * TWO_PI) / srD
                        val step2 = (effFreq * 2.46 * TWO_PI) / srD
                        val tauBody = 0.015 * srD
                        val tauOver = 0.0055 * srD
                        val tauAir = 0.055 * srD
                        for (s in firstSampleOffset until blockLen) {
                            gain += gainStep
                            val sampleAge = (blockSample + s - v.startSample).toDouble().coerceAtLeast(0.0)
                            val envBody = exp(-sampleAge / tauBody).toFloat()
                            val envOver = exp(-sampleAge / tauOver).toFloat()
                            val body = sin(p1).toFloat() * 0.78f * envBody +
                                sin(p2).toFloat() * 0.34f * envOver
                            val air = if (v.isWithAirCue) {
                                rngState = rngState * 1664525 + 1013904223
                                val white = ((rngState shr 16) and 0x7FFF) / 16384f - 1.0f
                                lp += 0.20f * (white - lp)
                                hp += 0.045f * (lp - hp)
                                (lp - hp) * 0.24f * exp(-sampleAge / tauAir).toFloat()
                            } else 0f
                            p1 += step1
                            p2 += step2
                            val out = (body + air) * v.peakGain
                            mixBufL[offset + s] += out * v.panGainL
                            mixBufR[offset + s] += out * v.panGainR
                        }
                        v.phase1 = p1
                        v.phase2 = p2
                        v.lpState = lp
                        v.breathHpState = hp
                        v.currentGain = targetGain
                        idx--
                        continue
                    }

                    // 0b. Bandpass-filtered sibilant /s/ and /sh/ fricative DSP (Phase 2 Breath Flow)
                    if (v.isFricativeNoise) {
                        val bp1 = if (v.isShFricative) fricShFilter1 else fricSFilter1
                        val bp2 = if (v.isShFricative) fricShFilter2 else fricSFilter2
                        var f1z1 = v.f1z1; var f1z2 = v.f1z2
                        var f2z1 = v.f2z1; var f2z2 = v.f2z2
                        for (s in firstSampleOffset until blockLen) {
                            gain += gainStep
                            rngState = rngState * 1664525 + 1013904223
                            val white = ((rngState shr 16) and 0x7FFF) / 16384f - 1.0f
                            val y1 = bp1.b0 * white + f1z1
                            f1z1 = -bp1.a1 * y1 + f1z2
                            f1z2 = -bp1.b0 * white - bp1.a2 * y1
                            val y2 = bp2.b0 * white + f2z1
                            f2z1 = -bp2.a1 * y2 + f2z2
                            f2z2 = -bp2.b0 * white - bp2.a2 * y2
                            val out = (y1 * 0.56f + y2 * 0.44f) * gain
                            mixBufL[offset + s] += out * v.panGainL
                            mixBufR[offset + s] += out * v.panGainR
                        }
                        v.f1z1 = f1z1; v.f1z2 = f1z2
                        v.f2z1 = f2z1; v.f2z2 = f2z2
                        v.currentGain = targetGain
                        idx--
                        continue
                    }

                    // 0c. Gentle muted wood tick for Inhale / Hold / Rest beats
                    if (v.isBreathPulse) {
                        var kp = v.knockPhase
                        val knockStep = (effFreq * TWO_PI) / srD
                        for (s in firstSampleOffset until blockLen) {
                            gain += gainStep
                            val sampleAge = (blockSample + s - v.startSample).toDouble().coerceAtLeast(0.0)
                            val wood = sin(kp).toFloat() * exp(-sampleAge / (0.014 * srD)).toFloat()
                            kp += knockStep
                            val out = wood * gain
                            mixBufL[offset + s] += out * v.panGainL
                            mixBufR[offset + s] += out * v.panGainR
                        }
                        v.knockPhase = kp
                        v.currentGain = targetGain
                        idx--
                        continue
                    }

                    // 1. Optional SoundFont2 sample playback path
                    val zone = v.sf2Zone
                    if (zone != null) {
                        val pcmData = zone.pcmData
                        val lastIdx = pcmData.size - 1
                        var pos = v.sf2Pos
                        val step = v.sf2PhaseStep
                        var lp = v.lpState
                        val lpAlpha = 0.42f

                        for (s in firstSampleOffset until blockLen) {
                            gain += gainStep
                            if (zone.looped && pos >= zone.loopEnd) {
                                val loopLen = (zone.loopEnd - zone.loopStart).coerceAtLeast(1)
                                pos = zone.loopStart + ((pos - zone.loopStart) % loopLen)
                            } else if (pos >= lastIdx) {
                                v.sf2Finished = true
                                break
                            }

                            val i0 = pos.toInt().coerceIn(0, lastIdx)
                            val i1 = (i0 + 1).coerceAtMost(lastIdx)
                            val frac = (pos - i0).toFloat()
                            val raw = (pcmData[i0] + (pcmData[i1] - pcmData[i0]) * frac) / 32768f
                            lp += lpAlpha * (raw - lp)
                            val samp = lp * gain
                            mixBufL[offset + s] += samp * v.panGainL
                            mixBufR[offset + s] += samp * v.panGainR
                            pos += step
                        }
                        v.sf2Pos = pos
                        v.lpState = lp
                        v.currentGain = targetGain
                        idx--
                        continue
                    }

                    // 2. Native VST 2.0 DSP engines
                    val isChoirLead = v.timbre == TimbreType.CHOIR_VOICE && !v.isPad

                    if (isChoirLead) {
                        val onsetT = (elapsedMid / (0.068 * srD)).coerceIn(0.0, 1.0)
                        val onsetSettle = 1.0 - 0.0082 * (1.0 - onsetT)
                        val vibRamp = min(1.0, elapsedMid / (0.34 * srD)) * 0.0034
                        val blockDt = blockLen / srD
                        val table = if (v.isHighRegister) choirHighTable else choirLowTable

                        for (c in 0 until 6) {
                            val nextLfo = (v.choirLfoPhases[c] + TWO_PI * CHOIR_VIB_HZ[c] * blockDt) % TWO_PI
                            v.choirLfoPhases[c] = nextLfo
                            // Organic pitch micro-wander + staggered entrance envelope
                            val drift = 1.0 + sin(nextLfo * 0.27) * 0.0009
                            val f = effFreq * onsetSettle * CHOIR_DETUNE[c] * drift * (1.0 + sin(nextLfo) * vibRamp)
                            choirSteps[c] = (f * TABLE_SIZE) / srD

                            val staggerSamples = CHOIR_STAGGER_SEC[c] * srD
                            choirGains[c] = ((elapsedMid - staggerSamples) / (0.035 * srD)).coerceIn(0.0, 1.0).toFloat()
                        }

                        val bank = if (v.isHighRegister) highFormantBank else lowFormantBank
                        val fb = bank.getValue(v.formant)
                        val consonantMix = when (fb.prefix) {
                            PrefixType.NONE -> 0f
                            else -> (1.0 - (elapsedMid / (0.055 * srD)).coerceIn(0.0, 1.0)).toFloat()
                        }

                        val f1 = fb.f1; val f2 = fb.f2; val f3 = fb.f3; val f4 = fb.f4; val f5 = fb.f5
                        var f1z1 = v.f1z1; var f1z2 = v.f1z2
                        var f2z1 = v.f2z1; var f2z2 = v.f2z2
                        var f3z1 = v.f3z1; var f3z2 = v.f3z2
                        var f4z1 = v.f4z1; var f4z2 = v.f4z2
                        var f5z1 = v.f5z1; var f5z2 = v.f5z2
                        var lp = v.lpState
                        var breathLp = v.breathHpState
                        var flutter = v.flutterPhase
                        val flutterStep = if (fb.flutterHz > 0.0) TWO_PI * fb.flutterHz / srD else 0.0
                        val sustainedBuzz = (v.formant == VowelFormant.VVV || v.formant == VowelFormant.ZZZ)
                        val breathAmt = fb.breathAmount + when {
                            fb.prefix == PrefixType.BREATH_H -> consonantMix * 0.07f
                            fb.prefix == PrefixType.FRICATIVE_V -> if (sustainedBuzz) 0.045f else consonantMix * 0.050f
                            fb.prefix == PrefixType.FRICATIVE_Z -> if (sustainedBuzz) 0.065f else consonantMix * 0.065f
                            else -> 0f
                        }
                        val stereoSpreadMix = if (monoSpeakerMode) 0f else if (wideStereoChoir) 0.78f else 0.44f

                        for (s in firstSampleOffset until blockLen) {
                            gain += gainStep

                            var cSumL = 0f
                            var cSumR = 0f
                            for (c in 0 until 6) {
                                val samp = lookupTable(table, v.choirPhases[c]) * choirGains[c]
                                cSumL += samp * CHOIR_PAN_L[c]
                                cSumR += samp * CHOIR_PAN_R[c]
                                var np = v.choirPhases[c] + choirSteps[c]
                                if (np >= TABLE_SIZE) np -= TABLE_SIZE
                                v.choirPhases[c] = np
                            }
                            cSumL *= 0.25f
                            cSumR *= 0.25f
                            val monoRaw = (cSumL + cSumR) * 0.5f
                            val stereoDiff = (cSumL - cSumR) * 0.5f

                            // High-passed air breath (>1.8 kHz) so breath adds silkiness without low rumble
                            rngState = rngState * 1664525 + 1013904223
                            val whiteNoise = ((rngState shr 16) and 0x7FFF) / 16384f - 1.0f
                            breathLp += 0.22f * (whiteNoise - breathLp)
                            val airyNoise = whiteNoise - breathLp

                            // Nasal closure dampens high partials smoothly during consonant glide
                            val nasalMuffle = if (fb.prefix == PrefixType.NASAL) 1.0f - 0.55f * consonantMix else 1.0f
                            val excited = monoRaw + airyNoise * breathAmt

                            lp += 0.24f * (monoRaw - lp)

                            val y1 = f1.b0 * excited + f1z1
                            f1z1 = -f1.a1 * y1 + f1z2
                            f1z2 = -f1.b0 * excited - f1.a2 * y1

                            val y2 = f2.b0 * excited + f2z1
                            f2z1 = -f2.a1 * y2 + f2z2
                            f2z2 = -f2.b0 * excited - f2.a2 * y2

                            val y3 = f3.b0 * excited + f3z1
                            f3z1 = -f3.a1 * y3 + f3z2
                            f3z2 = -f3.b0 * excited - f3.a2 * y3

                            val y4 = f4.b0 * monoRaw + f4z1
                            f4z1 = -f4.a1 * y4 + f4z2
                            f4z2 = -f4.b0 * monoRaw - f4.a2 * y4

                            val y5 = f5.b0 * monoRaw + f5z1
                            f5z1 = -f5.a1 * y5 + f5z2
                            f5z2 = -f5.b0 * monoRaw - f5.a2 * y5

                            var shapedCenter = lp * 0.26f +
                                y1 * fb.g1 +
                                (y2 * fb.g2 + y3 * fb.g3 + y4 * fb.g4 + y5 * fb.g5) * nasalMuffle

                            if (flutterStep > 0.0) {
                                shapedCenter *= (0.88f + 0.12f * sin(flutter).toFloat())
                                flutter += flutterStep
                                if (flutter >= TWO_PI) flutter -= TWO_PI
                            }

                            val outL = (shapedCenter + stereoDiff * stereoSpreadMix) * gain * v.panGainL
                            val outR = (shapedCenter - stereoDiff * stereoSpreadMix) * gain * v.panGainR
                            mixBufL[offset + s] += outL
                            mixBufR[offset + s] += outR
                        }

                        v.f1z1 = f1z1; v.f1z2 = f1z2
                        v.f2z1 = f2z1; v.f2z2 = f2z2
                        v.f3z1 = f3z1; v.f3z2 = f3z2
                        v.f4z1 = f4z1; v.f4z2 = f4z2
                        v.f5z1 = f5z1; v.f5z2 = f5z2
                        v.lpState = lp
                        v.breathHpState = breathLp
                        v.flutterPhase = flutter
                    } else if (v.timbre == TimbreType.PIANO && !v.isPad) {
                        // Physical modeled 3-string Piano + soundboard felt hammer thump
                        val brightnessDecay = exp(-elapsedMid / (0.62 * srD)).toFloat()
                        val hammerFactor = exp(-elapsedMid / (0.014 * srD)).toFloat()
                        val alpha = (0.14f + 0.40f * brightnessDecay + hammerFactor * 0.22f).coerceIn(0.08f, 0.78f)
                        val table = selectTable(TimbreType.PIANO, v.pianoZone, v.freqHz < 230.0)

                        // Slight stretch/unison coupling between 3 strings + tiny register inharmonicity detune on 3rd string
                        val bStretch = 1.0 + v.pianoInharmonicity * 0.5
                        val step1 = (v.freqHz * 0.99945 * TABLE_SIZE) / srD
                        val step2 = (v.freqHz * 1.00058 * TABLE_SIZE) / srD
                        val step3 = (v.freqHz * bStretch * TABLE_SIZE) / srD
                        val knockStep = (180.0 * TWO_PI) / srD

                        var p1 = v.phase1; var p2 = v.phase2; var p3 = v.phase3
                        var kp = v.knockPhase
                        var lp = v.lpState

                        for (s in firstSampleOffset until blockLen) {
                            gain += gainStep
                            val s1 = lookupTable(table, p1)
                            val s2 = lookupTable(table, p2)
                            val s3 = lookupTable(table, p3)
                            val rawStrings = s1 * 0.36f + s2 * 0.36f + s3 * 0.28f

                            val hammerTransient = if (hammerFactor > 0.01f) {
                                rngState = rngState * 1664525 + 1013904223
                                val felt = ((rngState shr 16) and 0x7FFF) / 16384f - 1.0f
                                val boardKnock = sin(kp).toFloat()
                                kp += knockStep
                                (felt * 0.09f + boardKnock * 0.14f) * hammerFactor
                            } else {
                                0f
                            }

                            val combined = rawStrings + hammerTransient
                            lp += alpha * (combined - lp)
                            // Gentle unison stereo image between strings 1 & 2 (collapsed when monoSpeakerMode active)
                            val stereoSpread = if (monoSpeakerMode) 0f else (s1 - s2) * 0.08f
                            val lowWarmBoost = if (bluetoothSpeakerMode && v.freqHz < 125.0) 1.15f else 1.0f
                            val outL = (lp + stereoSpread) * gain * lowWarmBoost * v.panGainL
                            val outR = (lp - stereoSpread) * gain * lowWarmBoost * v.panGainR
                            mixBufL[offset + s] += outL
                            mixBufR[offset + s] += outR

                            p1 += step1; if (p1 >= TABLE_SIZE) p1 -= TABLE_SIZE
                            p2 += step2; if (p2 >= TABLE_SIZE) p2 -= TABLE_SIZE
                            p3 += step3; if (p3 >= TABLE_SIZE) p3 -= TABLE_SIZE
                        }

                        v.phase1 = p1; v.phase2 = p2; v.phase3 = p3
                        v.knockPhase = kp
                        v.lpState = lp
                    } else if (v.timbre == TimbreType.RHODES && !v.isPad) {
                        // Warm Rhodes with percussive bell tine strike + gentle tremolo body
                        val brightnessDecay = exp(-elapsedMid / (0.85 * srD)).toFloat()
                        val tineEnv = exp(-elapsedMid / (0.085 * srD)).toFloat()
                        val alpha = (0.14f + 0.18f * brightnessDecay).coerceIn(0.08f, 0.42f)
                        val table = if (v.freqHz < 230.0) rhodesLowTable else rhodesHighTable
                        val step1 = (v.freqHz * 0.9993 * TABLE_SIZE) / srD
                        val step2 = (v.freqHz * 1.0007 * TABLE_SIZE) / srD
                        val tineStep = (v.freqHz * 7.01 * TWO_PI) / srD

                        var p1 = v.phase1; var p2 = v.phase2
                        var tp = v.tinePhase
                        var lp = v.lpState

                        for (s in firstSampleOffset until blockLen) {
                            gain += gainStep
                            val body = (lookupTable(table, p1) + lookupTable(table, p2)) * 0.5f
                            val tine = sin(tp).toFloat() * 0.22f * tineEnv
                            lp += alpha * (body - lp)
                            val sampleGain = (lp + tine) * gain
                            mixBufL[offset + s] += sampleGain * v.panGainL
                            mixBufR[offset + s] += sampleGain * v.panGainR

                            p1 += step1; if (p1 >= TABLE_SIZE) p1 -= TABLE_SIZE
                            p2 += step2; if (p2 >= TABLE_SIZE) p2 -= TABLE_SIZE
                            tp += tineStep; if (tp >= TWO_PI) tp -= TWO_PI
                        }
                        v.phase1 = p1; v.phase2 = p2; v.tinePhase = tp; v.lpState = lp
                    } else if (v.timbre == TimbreType.ORGAN && !v.isPad) {
                        // Choral Pipe Organ: dual 8' Principal rank + soft 16' sub-octave + wind chiff at attack
                        val chiffEnv = exp(-elapsedMid / (0.022 * srD)).toFloat()
                        val table = if (v.freqHz < 230.0) organLowTable else organHighTable
                        val step1 = (effFreq * 0.9991 * TABLE_SIZE) / srD
                        val step2 = (effFreq * 1.0009 * TABLE_SIZE) / srD
                        val stepSub = (effFreq * 0.5 * TABLE_SIZE) / srD
                        var p1 = v.phase1; var p2 = v.phase2; var p3 = v.phase3
                        var lp = v.lpState

                        for (s in firstSampleOffset until blockLen) {
                            gain += gainStep
                            val s1 = lookupTable(table, p1)
                            val s2 = lookupTable(table, p2)
                            val sub16 = lookupTable(organHighTable, p3)
                            val pipes = (s1 + s2) * 0.45f + sub16 * 0.18f
                            val chiff = if (chiffEnv > 0.02f) {
                                rngState = rngState * 1664525 + 1013904223
                                (((rngState shr 16) and 0x7FFF) / 16384f - 1.0f) * 0.055f * chiffEnv
                            } else 0f
                            lp += 0.34f * ((pipes + chiff) - lp)
                            val wid = if (monoSpeakerMode) 0f else (s1 - s2) * 0.14f
                            mixBufL[offset + s] += (lp + wid) * gain * v.panGainL
                            mixBufR[offset + s] += (lp - wid) * gain * v.panGainR
                            p1 += step1; if (p1 >= TABLE_SIZE) p1 -= TABLE_SIZE
                            p2 += step2; if (p2 >= TABLE_SIZE) p2 -= TABLE_SIZE
                            p3 += stepSub; if (p3 >= TABLE_SIZE) p3 -= TABLE_SIZE
                        }
                        v.phase1 = p1; v.phase2 = p2; v.phase3 = p3; v.lpState = lp
                    } else {
                        // Warm Pad (used for soft root/harmonic accompaniment bed)
                        val brightnessDecay = exp(-elapsedMid / (0.90 * srD)).toFloat()
                        val alpha = (0.10f + 0.06f * brightnessDecay).coerceIn(0.06f, 0.20f)
                        val table = if (v.freqHz < 230.0) rhodesLowTable else rhodesHighTable
                        val step1 = (v.freqHz * 0.9992 * TABLE_SIZE) / srD
                        val step2 = (v.freqHz * 1.0008 * TABLE_SIZE) / srD
                        var p1 = v.phase1; var p2 = v.phase2; var lp = v.lpState

                        for (s in firstSampleOffset until blockLen) {
                            gain += gainStep
                            val raw = (lookupTable(table, p1) + lookupTable(table, p2)) * 0.5f
                            lp += alpha * (raw - lp)
                            val samp = lp * gain
                            mixBufL[offset + s] += samp * v.panGainL
                            mixBufR[offset + s] += samp * v.panGainR
                            p1 += step1; if (p1 >= TABLE_SIZE) p1 -= TABLE_SIZE
                            p2 += step2; if (p2 >= TABLE_SIZE) p2 -= TABLE_SIZE
                        }
                        v.phase1 = p1; v.phase2 = p2; v.lpState = lp
                    }

                    v.currentGain = targetGain
                    idx--
                }
                offset += blockLen
            }

            // 8-channel Householder FDN Stereo Reverb + smooth soft ceiling
            val (wetMix, feedbackGain, dampKeep) = when (ambience) {
                AmbienceType.DRY -> Triple(0.0f, 0.0f, 0.5f)
                AmbienceType.STUDIO -> Triple(0.15f, 0.36f, 0.42f)
                AmbienceType.ROOM -> Triple(0.26f, 0.56f, 0.52f)
                AmbienceType.CATHEDRAL -> Triple(0.42f, 0.78f, 0.64f)
            }
            val dampNew = 1f - dampKeep

            val effectiveMasterGain = if (bluetoothSpeakerMode) MASTER_GAIN * 1.32f else MASTER_GAIN
            if (wetMix <= 0.001f) {
                for (i in 0 until BUFFER_FRAMES) {
                    val outL = softLimit(mixBufL[i] * effectiveMasterGain)
                    val outR = softLimit(mixBufR[i] * effectiveMasterGain)
                    if (monoSpeakerMode) {
                        val mono = ((outL + outR) * 0.5f * 32000f).toInt().coerceIn(-32767, 32767).toShort()
                        pcm[i * 2] = mono
                        pcm[i * 2 + 1] = mono
                    } else {
                        pcm[i * 2] = (outL * 32000f).toInt().coerceIn(-32767, 32767).toShort()
                        pcm[i * 2 + 1] = (outR * 32000f).toInt().coerceIn(-32767, 32767).toShort()
                    }
                }
            } else {
                for (i in 0 until BUFFER_FRAMES) {
                    val dryL = mixBufL[i] * effectiveMasterGain
                    val dryR = mixBufR[i] * effectiveMasterGain

                    var sum = 0f
                    var wetL = 0f
                    var wetR = 0f
                    for (ch in 0 until 8) {
                        val c = fdnCursors[ch]
                        val delayed = fdnBuffers[ch][c]
                        val filtered = fdnDamp[ch] * dampKeep + delayed * dampNew
                        fdnDamp[ch] = filtered
                        fdnOut[ch] = filtered
                        sum += filtered
                        if ((ch and 1) == 0) wetL += filtered else wetR += filtered
                    }
                    // Householder feedback matrix: fdnOut[ch] - (2/8) * sum
                    val householderScale = sum * 0.25f
                    for (ch in 0 until 8) {
                        val input = if ((ch and 1) == 0) dryL else dryR
                        val fb = (fdnOut[ch] - householderScale) * feedbackGain
                        val c = fdnCursors[ch]
                        fdnBuffers[ch][c] = input * 0.35f + fb
                        var nc = c + 1
                        if (nc >= fdnSizes[ch]) nc = 0
                        fdnCursors[ch] = nc
                    }

                    val outL = softLimit(dryL + wetL * wetMix * 0.52f)
                    val outR = softLimit(dryR + wetR * wetMix * 0.52f)
                    if (monoSpeakerMode) {
                        val mono = ((outL + outR) * 0.5f * 32000f).toInt().coerceIn(-32767, 32767).toShort()
                        pcm[i * 2] = mono
                        pcm[i * 2 + 1] = mono
                    } else {
                        pcm[i * 2] = (outL * 32000f).toInt().coerceIn(-32767, 32767).toShort()
                        pcm[i * 2 + 1] = (outR * 32000f).toInt().coerceIn(-32767, 32767).toShort()
                    }
                }
            }

            totalSamples.addAndGet(BUFFER_FRAMES.toLong())
            val track = audioTrack ?: break
            val written = track.write(pcm, 0, pcm.size, AudioTrack.WRITE_BLOCKING)
            if (written < 0) break
        }
    }

    private fun selectTable(timbre: TimbreType, pianoZone: Int, isLow: Boolean): FloatArray {
        return when (timbre) {
            TimbreType.PIANO, TimbreType.PIANO_AND_CHOIR -> when (pianoZone) {
                0 -> pianoZone0
                1 -> pianoZone1
                2 -> pianoZone2
                else -> pianoZone3
            }
            TimbreType.RHODES -> if (isLow) rhodesLowTable else rhodesHighTable
            TimbreType.ORGAN -> if (isLow) organLowTable else organHighTable
            TimbreType.CHOIR_VOICE -> if (isLow) choirLowTable else choirHighTable
        }
    }

    private fun lookupTable(table: FloatArray, phase: Double): Float {
        val i0 = phase.toInt() and TABLE_MASK
        val i1 = (i0 + 1) and TABLE_MASK
        val frac = (phase - phase.toInt()).toFloat()
        return table[i0] + (table[i1] - table[i0]) * frac
    }

    private fun softLimit(x: Float): Float {
        val a = abs(x)
        if (a <= 0.82f) return x
        val excess = (a - 0.82f) / 0.16f
        val limited = 0.82f + 0.16f * tanh(excess.toDouble()).toFloat()
        return if (x >= 0f) limited else -limited
    }

    private fun envelopeBeforeRelease(
        v: ActiveVoice,
        elapsed: Double,
        attackPiano: Double,
        attackSustain: Double,
        attackOrgan: Double,
        attackChoir: Double
    ): Double {
        val attack = when {
            v.isPad -> attackSustain
            v.timbre == TimbreType.PIANO -> attackPiano
            v.timbre == TimbreType.ORGAN -> attackOrgan
            v.timbre == TimbreType.CHOIR_VOICE -> attackChoir
            else -> attackSustain
        }
        if (elapsed < attack) return (elapsed / attack).coerceIn(0.0, 1.0)
        return if (v.timbre == TimbreType.PIANO && !v.isPad) {
            val decayElapsed = elapsed - attack
            val sustainFloor = if (v.durationSamples < 0L) 0.18 else 0.28
            sustainFloor + (1.0 - sustainFloor) * exp(-decayElapsed / v.pianoDecaySamples)
        } else {
            0.90
        }
    }
}
