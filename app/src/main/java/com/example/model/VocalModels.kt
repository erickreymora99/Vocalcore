package com.example.model

import android.util.Base64
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.VocalCorColors
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.pow
import kotlin.math.roundToInt

enum class AppTab {
    STUDIO, ROUTINES, TUNER, SETTINGS
}

enum class NoteNotation(val key: String, val label: String) {
    LATIN("latin", "Do – Re – Mi"),
    ANGLO("anglo", "C – D – E");

    companion object {
        fun fromKey(key: String?): NoteNotation = entries.firstOrNull { it.key == key } ?: LATIN
    }
}

enum class VowelIpaPreference(val key: String, val label: String) {
    PURE_ES("es", "Vocales puras [i e a o u]"),
    ANGLO("anglo", "Abiertas /ɛ ɔ/")
}

enum class EvidenceLevel(val code: String, val label: String) {
    A("A", "[A] Estudio o revisión con revisión por pares"),
    B("B", "[B] Literatura pedagógica especializada"),
    C("C", "[C] Práctica habitual de dirección coral"),
    D("D", "[D] Criterio de diseño")
}

enum class TunerConfidence(val label: String) {
    HIGH("Confianza alta"),
    MEDIUM("Confianza media"),
    LOW("Confianza baja · señal inestable")
}

enum class WarmupPhase(val order: Int, val label: String) {
    BODY(1, "Cuerpo y alineación"),
    BREATH(2, "Respiración"),
    SOVT(3, "Encendido SOVT"),
    ONSET(4, "Inicio del sonido"),
    RESONANCE(5, "Resonancia"),
    EXTENSION(6, "Extensión y puente"),
    AGILITY(7, "Agilidad"),
    UNIFICATION(8, "Unificación"),
    COOLDOWN(9, "Enfriamiento")
}

enum class UserRole(val key: String, val label: String) {
    SOLO("solo", "Corista (General)"),
    DIRECTOR("dir", "Director (SATB)"),
    SOPRANO("3", "Soprano"),
    MEZZO("2", "Mezzo / Contralto"),
    TENOR("1", "Tenor"),
    BASS("0", "Barítono / Bajo");

    val voiceIndex: Int?
        get() = when (this) {
            BASS -> 0
            TENOR -> 1
            MEZZO -> 2
            SOPRANO -> 3
            else -> null
        }

    companion object {
        fun fromKey(key: String?): UserRole = entries.firstOrNull { it.key == key } ?: SOLO
    }
}

enum class ThemeMode(val key: String, val label: String) {
    AUTO("auto", "Automático"),
    LIGHT("light", "Claro"),
    DARK("dark", "Oscuro");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: AUTO
    }
}

enum class TimbreType(val key: String, val label: String) {
    PIANO("pia", "Piano físico"),
    CHOIR_VOICE("voc", "Coro vocal"),
    PIANO_AND_CHOIR("pac", "Piano + Coro"),
    RHODES("ep", "Rhodes cálido"),
    ORGAN("org", "Órgano coral");

    companion object {
        fun fromKey(key: String?): TimbreType = entries.firstOrNull { it.key == key } ?: PIANO
    }
}

enum class AmbienceType(val key: String, val label: String) {
    DRY("dry", "Seco"),
    STUDIO("studio", "Estudio íntimo"),
    ROOM("room", "Sala de conciertos"),
    CATHEDRAL("cathedral", "Catedral");

    companion object {
        fun fromKey(key: String?): AmbienceType = entries.firstOrNull { it.key == key } ?: ROOM
    }
}

enum class TuningSystem(val key: String, val label: String) {
    EQUAL("equal", "Temperamento igual"),
    JUST("just", "Entonación justa (a capella)");

    companion object {
        fun fromKey(key: String?): TuningSystem = entries.firstOrNull { it.key == key } ?: EQUAL
    }
}

enum class BreathPhase(val label: String, val instruction: String) {
    IDLE("Listo", "Prepara costillas y abdomen suelto"),
    INHALE("Inhala", "Toma aire silencioso abriendo costillas"),
    HOLD("Contén", "Suspende el aire sin cerrar la garganta"),
    EXHALE("Expulsa", "Dosifica el aire constante en /s/–/sh/"),
    REST("Suelta", "Relaja abdomen antes de volver a inhalar")
}

enum class ChordQuality(
    val shortLabel: String,
    val label: String,
    val intervals: IntArray
) {
    MAJOR("Maj", "Mayor", intArrayOf(0, 7, 12, 16)),
    MINOR("min", "Menor", intArrayOf(0, 7, 12, 15)),
    DOM7("7", "Séptima", intArrayOf(0, 10, 12, 16)),
    MAJ7("Maj7", "Mayor 7ª", intArrayOf(0, 11, 12, 16)),
    SUS4("sus4", "Sus4", intArrayOf(0, 7, 12, 17)),
    DIM("dim", "Disminuido", intArrayOf(0, 6, 12, 15)),
    OPEN5("5ª", "Quinta abierta", intArrayOf(0, 7, 12, 19))
}

enum class SweepDirection(val key: String, val label: String) {
    UP_DOWN("ud", "Subir y bajar"),
    UP("up", "Solo subir"),
    DOWN("down", "Solo bajar");

    companion object {
        fun fromKey(key: String?): SweepDirection = entries.firstOrNull { it.key == key } ?: UP_DOWN
    }
}

enum class GuideVoiceMode(val key: String, val label: String) {
    MEN("m", "Voz grave"),
    WOMEN("w", "Voz aguda"),
    BOTH("b", "Ambas");

    companion object {
        fun fromKey(key: String?): GuideVoiceMode = entries.firstOrNull { it.key == key } ?: MEN
    }
}

enum class DirectorFocus(val key: String, val label: String) {
    WOMEN_ONLY("wom", "Agudas"),
    MEN_ONLY("men", "Graves"),
    ALL("all", "Todas"),
    CHORD("chord", "Acorde");

    companion object {
        fun fromKey(key: String?): DirectorFocus = entries.firstOrNull { it.key == key } ?: ALL
    }
}

enum class CoachMode(val key: String, val label: String) {
    CALL_RESPONSE("cr", "Escucha y repite"),
    SIMULTANEOUS("sim", "Simultáneo"),
    DEMO("demo", "Demo");

    companion object {
        fun fromKey(key: String?): CoachMode = entries.firstOrNull { it.key == key } ?: CALL_RESPONSE
    }
}

enum class ExerciseStyle(val label: String) {
    LEGATO("Legato"),
    STACCATO("Staccato"),
    SUSTAIN("Sostenido")
}

enum class ExerciseCategory(val label: String) {
    SOVT("Encendido y SOVT"),
    RESONANCE("Resonancia y vocales"),
    AGILITY("Agilidad y aire"),
    BRIDGE_BLEND("Puente y unificación")
}

enum class VoiceZoneStatus { OK, LOW_BRIDGE, HIGH_BRIDGE, OUT }

enum class VocalRegister(val label: String, val tip: String) {
    CHEST_LOW("Pecho grave", "Resonancia frontal ligera, cero presión cervical"),
    CHEST_MID("Zona cómoda", "Emisión natural en la máscara, nivel mezzoforte suave"),
    MIXED("Voz mixta", "Aligera el peso de pecho preparando el pasaje"),
    PASSAGGIO("Zona de pasaje", "Cobertura suave sin apretar ni ensanchar vocales"),
    HEAD("Voz de cabeza", "Sonido flotado, espacio vertical y aire continuo"),
    OUT_OF_RANGE("Extensión límite", "Usa «+ Puente» solo con dinámica ligera")
}

enum class AlertLevel { INFO, ENTER, WARN, STOP }

/**
 * Zonas orientativas de pasaje (editables por el usuario o tras prueba de tesitura;
 * las fuentes difieren según fisionomía y cuerda, por lo que nunca son fijas).
 */
data class PassaggioZone(
    val firstPassaggioMidi: Int,
    val secondPassaggioMidi: Int
)

data class VoicePart(
    val index: Int,
    val shortName: String,
    val fullName: String,
    val loComfort: Int,
    val hiComfort: Int,
    val loFull: Int,
    val hiFull: Int,
    val shift: Int,
    val lowBridgeMsg: String,
    val highBridgeMsg: String
) {
    fun effectiveLo(bridge: Boolean): Int = if (bridge) loFull else loComfort
    fun effectiveHi(bridge: Boolean): Int = if (bridge) hiFull else hiComfort

    fun color(colors: VocalCorColors): Color = when (index) {
        0 -> colors.bass
        1 -> colors.tenor
        2 -> colors.mezzo
        else -> colors.soprano
    }
}

data class ExerciseEvent(
    val notes: List<Int>,
    val beats: Float,
    val staccatoSecFactor: Float? = null,
    val syllable: String,
    val vowel: String = syllable,
    val ipaEs: String = "",
    val ipaAnglo: String = ipaEs,
    val modVowel: String = vowel,
    val scaleDegree: String = "1"
) {
    fun displayVowel(allowMod: Boolean, abovePassaggio: Boolean): String =
        if (allowMod && abovePassaggio) modVowel else vowel

    fun displayIpa(pref: VowelIpaPreference): String =
        if (pref == VowelIpaPreference.ANGLO) ipaAnglo else ipaEs
}

data class VocalExercise(
    val index: Int,
    val id: String = "ex_$index",
    val name: String,
    val phase: WarmupPhase = WarmupPhase.RESONANCE,
    val category: ExerciseCategory,
    val style: ExerciseStyle,
    val goal: String,
    val how: String,
    val avoid: String,
    val dirGoal: String,
    val dirHow: String,
    val dirAvoid: String,
    val events: List<ExerciseEvent>,
    val tailBeats: Float = 2f,
    val scalePatternLabel: String = "1-3-5-3-1",
    val defaultBpm: Int = 88,
    val descendFirst: Boolean = false,
    val stepSemitones: Int = 1,
    val comfortRangeHint: String = "Zona cómoda",
    val dynamicMarking: String = "mf suave",
    val safetyNotice: String = ChoralCatalog.SAFETY_NOTICE,
    val evidenceLevel: EvidenceLevel = EvidenceLevel.C,
    val isGuidedOnly: Boolean = false,
    val usesSovtTimer: Boolean = false,
    val isExtensionPhase: Boolean = false,
    val defaultGuidedSeconds: Int = 45
) {
    val totalBeats: Float get() = events.sumOf { it.beats.toDouble() }.toFloat()
    val minOffset: Int get() = events.flatMap { it.notes }.minOrNull() ?: 0
    val maxOffset: Int get() = events.flatMap { it.notes }.maxOrNull() ?: 0
}

data class RoutineStep(
    val exerciseIndex: Int,
    val bpm: Int,
    val steps: Int,
    val mode: SweepDirection,
    val label: String,
    val durationSecOverride: Int? = null
)

data class VocalRoutine(
    val id: String,
    val name: String,
    val accentColor: Color,
    val description: String,
    val tags: List<String>,
    val steps: List<RoutineStep>
) {
    fun estimatedMinutes(exercises: List<VocalExercise>, sovtDurationSec: Int = 75): Int {
        var sec = 0.0
        for (st in steps) {
            val ex = exercises[st.exerciseIndex]
            sec += when {
                st.durationSecOverride != null -> st.durationSecOverride.toDouble()
                ex.usesSovtTimer -> sovtDurationSec.toDouble()
                ex.isGuidedOnly -> ex.defaultGuidedSeconds.toDouble()
                else -> st.steps * (3.5 + ex.totalBeats + ex.tailBeats) * (60.0 / st.bpm)
            }
        }
        return (sec / 60.0).roundToInt().coerceAtLeast(1)
    }
}

data class VoiceClassification(
    val profileName: String,
    val role: UserRole,
    val satbIndex: Int
)

object NoteHelper {
    const val MIN_MIDI = 36 // C2
    const val MAX_MIDI = 84 // C6

    private val LATIN_NAMES = listOf(
        "Do", "Do♯", "Re", "Re♯", "Mi", "Fa", "Fa♯", "Sol", "Sol♯", "La", "La♯", "Si"
    )
    private val ANGLO_NAMES = listOf(
        "C", "C♯", "D", "D♯", "E", "F", "F♯", "G", "G♯", "A", "A♯", "B"
    )

    private val JUST_RATIOS = doubleArrayOf(
        1.0,
        16.0 / 15.0,
        9.0 / 8.0,
        6.0 / 5.0,
        5.0 / 4.0,
        4.0 / 3.0,
        45.0 / 32.0,
        3.0 / 2.0,
        8.0 / 5.0,
        5.0 / 3.0,
        7.0 / 4.0,
        15.0 / 8.0
    )

    fun noteName(midi: Int, notation: NoteNotation = NoteNotation.LATIN): String {
        val idx = ((midi % 12) + 12) % 12
        val oct = Math.floorDiv(midi, 12) - 1
        val names = if (notation == NoteNotation.ANGLO) ANGLO_NAMES else LATIN_NAMES
        return "${names[idx]}$oct"
    }

    fun pitchClassName(midi: Int, notation: NoteNotation = NoteNotation.LATIN): String {
        val idx = ((midi % 12) + 12) % 12
        val names = if (notation == NoteNotation.ANGLO) ANGLO_NAMES else LATIN_NAMES
        return names[idx]
    }

    fun frequencyHz(midi: Int, a4Hz: Int = 440): Float {
        val freq = a4Hz * 2.0.pow((midi - 69) / 12.0)
        return (freq * 10.0).roundToInt() / 10f
    }

    fun frequencyHzDouble(
        midi: Int,
        a4Hz: Int = 440,
        tuningSystem: TuningSystem = TuningSystem.EQUAL,
        tonalRootMidi: Int = midi
    ): Double {
        if (tuningSystem == TuningSystem.EQUAL) {
            return a4Hz * 2.0.pow((midi - 69) / 12.0)
        }
        val rootFreq = a4Hz * 2.0.pow((tonalRootMidi - 69) / 12.0)
        val semitoneDiff = midi - tonalRootMidi
        val octaves = Math.floorDiv(semitoneDiff, 12)
        val pc = ((semitoneDiff % 12) + 12) % 12
        return rootFreq * JUST_RATIOS[pc] * 2.0.pow(octaves.toDouble())
    }

    fun midiFromFrequency(freqHz: Float, a4Hz: Int = 440): Double {
        return 69.0 + 12.0 * kotlin.math.log2(freqHz.toDouble() / a4Hz.toDouble())
    }

    fun isBlackKey(midi: Int): Boolean = ((midi % 12) + 12) % 12 in setOf(1, 3, 6, 8, 10)
}

object RoutineShareCodec {
    private const val PREFIX = "VOCALCOR1:"

    fun encode(routine: VocalRoutine): String {
        val root = JSONObject().apply {
            put("n", routine.name.take(42))
            put("d", routine.description.take(120))
            val arr = JSONArray()
            routine.steps.take(12).forEach { st ->
                arr.put(
                    JSONObject().apply {
                        put("e", st.exerciseIndex)
                        put("b", st.bpm)
                        put("s", st.steps)
                        put("m", st.mode.key)
                        put("l", st.label.take(48))
                        if (st.durationSecOverride != null) put("t", st.durationSecOverride)
                    }
                )
            }
            put("st", arr)
        }
        val b64 = Base64.encodeToString(
            root.toString().toByteArray(Charsets.UTF_8),
            Base64.NO_WRAP or Base64.URL_SAFE
        )
        return PREFIX + b64
    }

    data class ImportedRoutine(
        val name: String,
        val description: String,
        val steps: List<RoutineStep>
    )

    fun decode(rawInput: String): ImportedRoutine? {
        val trimmed = rawInput.trim()
        val payload = if (trimmed.startsWith(PREFIX)) trimmed.removePrefix(PREFIX) else trimmed
        return try {
            val jsonStr = String(Base64.decode(payload, Base64.URL_SAFE or Base64.NO_WRAP), Charsets.UTF_8)
            val obj = JSONObject(jsonStr)
            val name = obj.optString("n").trim().take(42)
            if (name.isEmpty()) return null
            val desc = obj.optString("d").trim().take(120)
            val arr = obj.optJSONArray("st") ?: return null
            val steps = mutableListOf<RoutineStep>()
            for (i in 0 until arr.length().coerceAtMost(12)) {
                val item = arr.optJSONObject(i) ?: continue
                val exIdx = item.optInt("e", 0).coerceIn(0, ChoralCatalog.exercises.lastIndex)
                val bpm = item.optInt("b", 88).coerceIn(56, 152)
                val count = item.optInt("s", 6).coerceIn(1, 14)
                val mode = SweepDirection.fromKey(item.optString("m"))
                val label = item.optString("l").ifBlank { ChoralCatalog.exercises[exIdx].name }.take(48)
                val dur = if (item.has("t")) item.optInt("t") else null
                steps.add(RoutineStep(exIdx, bpm, count, mode, label, dur))
            }
            if (steps.isEmpty()) return null
            ImportedRoutine(name, desc, steps)
        } catch (_: Throwable) {
            null
        }
    }
}

object ChoralCatalog {
    const val SAFETY_NOTICE = "Si sientes dolor, mareo o ronquera, detente."

    // Zonas orientativas de primer y segundo pasaje por cuerda (editables por usuario/director)
    val defaultPassaggioZones = listOf(
        PassaggioZone(firstPassaggioMidi = 58, secondPassaggioMidi = 63), // Bajo/Barítono (~Sib3 / Mib4)
        PassaggioZone(firstPassaggioMidi = 62, secondPassaggioMidi = 67), // Tenor (~Re4 / Sol4)
        PassaggioZone(firstPassaggioMidi = 64, secondPassaggioMidi = 76), // Mezzo/Alto (~Mi4 / Mi5)
        PassaggioZone(firstPassaggioMidi = 65, secondPassaggioMidi = 77)  // Soprano (~Fa4 / Fa5)
    )

    val defaultVoices = listOf(
        VoicePart(
            index = 0,
            shortName = "Bajos",
            fullName = "Barítonos / Bajos",
            loComfort = 43, hiComfort = 60,
            loFull = 38, hiFull = 65,
            shift = 0,
            lowBridgeMsg = "Registro grave: flujo de aire continuo sin presionar la barbilla",
            highBridgeMsg = "Zona de pasaje grave: vocal estable, volumen moderado"
        ),
        VoicePart(
            index = 1,
            shortName = "Tenor",
            fullName = "Tenores",
            loComfort = 47, hiComfort = 64,
            loFull = 45, hiFull = 69,
            shift = 0,
            lowBridgeMsg = "Centro grave: sonido adelante sin empujar",
            highBridgeMsg = "Zona de pasaje tenor: aligera el volumen manteniendo vocal clara"
        ),
        VoicePart(
            index = 2,
            shortName = "Mezzo",
            fullName = "Mezzos / Contraltos",
            loComfort = 55, hiComfort = 72,
            loFull = 52, hiFull = 77,
            shift = 12,
            lowBridgeMsg = "Registro grave: mezcla ligera y postura erguida",
            highBridgeMsg = "Zona de pasaje: evita abrir lateralmente al subir"
        ),
        VoicePart(
            index = 3,
            shortName = "Sopra.",
            fullName = "Sopranos",
            loComfort = 60, hiComfort = 76,
            loFull = 57, hiFull = 84,
            shift = 12,
            lowBridgeMsg = "Centro grave: entrada suave sobre el aire",
            highBridgeMsg = "Zona de pasaje agudo: espacio vertical y aire continuo"
        )
    )

    val exercises = listOf(
        // 0 · Fase 1: Cuerpo y alineación
        VocalExercise(
            index = 0,
            id = "body_align",
            name = "Alineación corporal",
            phase = WarmupPhase.BODY,
            category = ExerciseCategory.SOVT,
            style = ExerciseStyle.SUSTAIN,
            goal = "Preparar la postura de ensayo y soltar cuello y hombros antes de cantar.",
            how = "Pies al ancho de caderas, rodillas sueltas, hombros bajos y mirada al frente en silencio.",
            avoid = "No bloquees las rodillas ni adelantes la cabeza.",
            dirGoal = "Alinear al grupo desde el apoyo hasta la cabeza sin tensión.",
            dirHow = "Revisar cuello largo, pecho tranquilo y brazos sueltos durante 30–45 s.",
            dirAvoid = "Gesto lento hacia arriba con las palmas pidiendo calma.",
            events = listOf(
                ExerciseEvent(listOf(0), 4f, syllable = "POSTURA", vowel = "—", ipaEs = "en silencio", scaleDegree = "—")
            ),
            tailBeats = 1f,
            scalePatternLabel = "Guía silenciosa",
            defaultBpm = 72,
            descendFirst = false,
            dynamicMarking = "Silencio",
            evidenceLevel = EvidenceLevel.C,
            isGuidedOnly = true,
            defaultGuidedSeconds = 45
        ),
        // 1 · Fase 2: Respiración
        VocalExercise(
            index = 1,
            id = "breath_flow",
            name = "Respiración y control de aire",
            phase = WarmupPhase.BREATH,
            category = ExerciseCategory.SOVT,
            style = ExerciseStyle.STACCATO,
            goal = "Coordinar inhalación silenciosa, suspensión suave y salida controlada de aire /s/–/sh/.",
            how = "Sigue el ciclo Inhala → Contén → Expulsa (/s/–/sh/) → Suelta. Ajusta los tiempos abajo para entrenar capacidad.",
            avoid = "No levantes los hombros al inhalar ni cierres la garganta al contener.",
            dirGoal = "Sincronizar la respiración grupal y ampliar la capacidad de aire del coro antes de fonar.",
            dirHow = "Marca con tus manos Inhala, Contén y la dosificación constante en /s/ hacia /sh/.",
            dirAvoid = "Gesto amplio en bloque indicando expansión costal sin tensión.",
            events = listOf(
                ExerciseEvent(listOf(0), 1f, 0.45f, "s", "s", "/s/", "/s/", scaleDegree = "1"),
                ExerciseEvent(listOf(0), 1f, 0.45f, "s", "s", "/s/", "/s/", scaleDegree = "2"),
                ExerciseEvent(listOf(0), 1f, 0.45f, "s", "s", "/s/", "/s/", scaleDegree = "3"),
                ExerciseEvent(listOf(0), 1f, 0.65f, "shhh", "sh", "/ʃ/", "/ʃ/", scaleDegree = "4")
            ),
            tailBeats = 2f,
            scalePatternLabel = "Ciclo ajustable 60–80 ppm",
            defaultBpm = 72,
            descendFirst = false,
            dynamicMarking = "Aire sin tono",
            evidenceLevel = EvidenceLevel.B,
            isGuidedOnly = true,
            defaultGuidedSeconds = 45
        ),
        // 2 · Fase 3: Encendido SOVT (trino / hum)
        VocalExercise(
            index = 2,
            id = "sovt_lip_trill",
            name = "Encendido SOVT (brrr)",
            phase = WarmupPhase.SOVT,
            category = ExerciseCategory.SOVT,
            style = ExerciseStyle.LEGATO,
            goal = "Iniciar la vibración vocal con baja presión usando tracto semiocluido.",
            how = "Haz trino de labios «brrr» o murmullo suave /m/ descendiendo desde tu zona cómoda.",
            avoid = "No empujes volumen ni comprimas la garganta; mantén duración breve.",
            dirGoal = "Encender el coro con trino suave de quinta descendente sin volumen alto.",
            dirHow = "Empezar en centro cómodo, bajar primero y ofrecer /v/ o /m/ si falta trino.",
            dirAvoid = "Gesto amplio descendente, indicando dinamismo ligero.",
            events = listOf(
                ExerciseEvent(listOf(7), 1f, syllable = "brrr", vowel = "u", ipaEs = "[ʙ / m]", scaleDegree = "5"),
                ExerciseEvent(listOf(5), 1f, syllable = "brrr", vowel = "u", ipaEs = "[ʙ / m]", scaleDegree = "4"),
                ExerciseEvent(listOf(4), 1f, syllable = "brrr", vowel = "u", ipaEs = "[ʙ / m]", scaleDegree = "3"),
                ExerciseEvent(listOf(2), 1f, syllable = "brrr", vowel = "u", ipaEs = "[ʙ / m]", scaleDegree = "2"),
                ExerciseEvent(listOf(0), 2f, syllable = "brrr", vowel = "u", ipaEs = "[ʙ / m]", scaleDegree = "1")
            ),
            tailBeats = 2f,
            scalePatternLabel = "5-4-3-2-1",
            defaultBpm = 88,
            descendFirst = true,
            dynamicMarking = "mp",
            evidenceLevel = EvidenceLevel.A,
            usesSovtTimer = true
        ),
        // 3 · Fase 3: SOVT fricativa /v/ o lengua /r/
        VocalExercise(
            index = 3,
            id = "sovt_fricative",
            name = "Fricativa sonora (/v/ – /z/)",
            phase = WarmupPhase.SOVT,
            category = ExerciseCategory.SOVT,
            style = ExerciseStyle.LEGATO,
            goal = "Estabilizar el flujo de aire mediante fricativa sonora continua.",
            how = "Mantén una «v» o «z» ligera recorriendo el arpegio suave sin apretar mandíbula.",
            avoid = "Evita tensar la punta de la lengua o soplar con fuerza excesiva.",
            dirGoal = "Alternativa SOVT clara para todo el coro en arpegio corto.",
            dirHow = "Comprobar que la vibración de labios o dientes esté suelta.",
            dirAvoid = "Mano fluida en arco corto pidiendo continuidad.",
            events = listOf(
                ExerciseEvent(listOf(0), 1f, syllable = "vvv", vowel = "v", ipaEs = "[v]", scaleDegree = "1"),
                ExerciseEvent(listOf(4), 1f, syllable = "vvv", vowel = "v", ipaEs = "[v]", scaleDegree = "3"),
                ExerciseEvent(listOf(7), 1f, syllable = "vvv", vowel = "v", ipaEs = "[v]", scaleDegree = "5"),
                ExerciseEvent(listOf(4), 1f, syllable = "vvv", vowel = "v", ipaEs = "[v]", scaleDegree = "3"),
                ExerciseEvent(listOf(0), 2f, syllable = "zzz", vowel = "z", ipaEs = "[z]", scaleDegree = "1")
            ),
            tailBeats = 2f,
            scalePatternLabel = "1-3-5-3-1",
            defaultBpm = 86,
            descendFirst = false,
            dynamicMarking = "mp",
            evidenceLevel = EvidenceLevel.A,
            usesSovtTimer = true
        ),
        // 4 · Fase 4: Inicio del sonido (onset)
        VocalExercise(
            index = 4,
            id = "onset_coordinated",
            name = "Inicio coordinado (m–u / z–a)",
            phase = WarmupPhase.ONSET,
            category = ExerciseCategory.SOVT,
            style = ExerciseStyle.STACCATO,
            goal = "Lograr un ataque suave apoyando el inicio en consonante sonora antes de la vocal.",
            how = "Enlaza «m–u», «z–a» o «ng–a» en cinco notas iguales sin golpes secos de garganta.",
            avoid = "No ataques con golpe duro ni escape de aire aspirado.",
            dirGoal = "Igualar el inicio simultáneo del coro evitando ataques duros.",
            dirHow = "Pedir consonante sonora previa a la vocal en pulso de 72–88 ppm.",
            dirAvoid = "Gesto preciso y blando de muñeca por cada nota.",
            events = listOf(
                ExerciseEvent(listOf(0), 1f, 0.72f, "mu", "u", "[m–u]", "[m–u]", scaleDegree = "1"),
                ExerciseEvent(listOf(0), 1f, 0.72f, "mu", "u", "[m–u]", "[m–u]", scaleDegree = "1"),
                ExerciseEvent(listOf(0), 1f, 0.72f, "za", "a", "[z–a]", "[z–ɑ]", scaleDegree = "1"),
                ExerciseEvent(listOf(0), 1f, 0.72f, "za", "a", "[z–a]", "[z–ɑ]", scaleDegree = "1"),
                ExerciseEvent(listOf(0), 2f, syllable = "nga", vowel = "a", ipaEs = "[ŋ–a]", ipaAnglo = "[ŋ–ɑ]", scaleDegree = "1")
            ),
            tailBeats = 2f,
            scalePatternLabel = "1-1-1-1-1",
            defaultBpm = 80,
            descendFirst = false,
            dynamicMarking = "mp–mf",
            evidenceLevel = EvidenceLevel.C
        ),
        // 5 · Fase 5: Resonancia (/n/ descendente en nu–no)
        VocalExercise(
            index = 5,
            id = "resonance_nu",
            name = "Resonancia frontal (nu – no)",
            phase = WarmupPhase.RESONANCE,
            category = ExerciseCategory.RESONANCE,
            style = ExerciseStyle.LEGATO,
            goal = "Trasladar la vibración nasal (/n/) hacia vocales redondas y frontales sin esfuerzo.",
            how = "Canta 5-4-3-2-1 sobre «nu – no – nu» manteniendo colocación frontal continua.",
            avoid = "No dejes caer la vocal hacia atrás ni rompas la línea al resolver en la tónica.",
            dirGoal = "Conectar consonante nasal /n/ con vocales estables en escala descendente.",
            dirHow = "Avanzar de semitono en semitono en legato a volumen medio suave.",
            dirAvoid = "Mano proyectando hacia adelante con línea continua.",
            events = listOf(
                ExerciseEvent(listOf(7), 1f, syllable = "nu", vowel = "u", ipaEs = "[n–u]", scaleDegree = "5"),
                ExerciseEvent(listOf(5), 1f, syllable = "nu", vowel = "u", ipaEs = "[n–u]", scaleDegree = "4"),
                ExerciseEvent(listOf(4), 1f, syllable = "no", vowel = "o", ipaEs = "[n–o]", ipaAnglo = "[n–ɔ]", scaleDegree = "3"),
                ExerciseEvent(listOf(2), 1f, syllable = "no", vowel = "o", ipaEs = "[n–o]", ipaAnglo = "[n–ɔ]", scaleDegree = "2"),
                ExerciseEvent(listOf(0), 2f, syllable = "nu", vowel = "u", ipaEs = "[n–u]", scaleDegree = "1")
            ),
            tailBeats = 2f,
            scalePatternLabel = "5-4-3-2-1",
            defaultBpm = 88,
            descendFirst = true,
            dynamicMarking = "mf suave",
            evidenceLevel = EvidenceLevel.B
        ),
        // 6 · Fase 5: Resonancia vocales redondas
        VocalExercise(
            index = 6,
            id = "resonance_round",
            name = "Resonancia en /o/ y /u/",
            phase = WarmupPhase.RESONANCE,
            category = ExerciseCategory.RESONANCE,
            style = ExerciseStyle.LEGATO,
            goal = "Favorecer espacio interno amplio con vocales redondeadas en la zona media.",
            how = "Enlaza «no – nu» en cinco grados sin apretar labios ni elevar la laringe.",
            avoid = "No oscurezcas de más ni ensanches la boca horizontalmente.",
            dirGoal = "Equilibrar el timbre coral sobre vocales altas antes de ampliar rango.",
            dirHow = "Cuidar que altos y tenores mantengan foco frontal en el 5º grado.",
            dirAvoid = "Gesto circular indicando espacio suave.",
            events = listOf(
                ExerciseEvent(listOf(0), 1f, syllable = "nu", vowel = "u", ipaEs = "[u]", modVowel = "u", scaleDegree = "1"),
                ExerciseEvent(listOf(2), 1f, syllable = "nu", vowel = "u", ipaEs = "[u]", modVowel = "u", scaleDegree = "2"),
                ExerciseEvent(listOf(4), 1f, syllable = "no", vowel = "o", ipaEs = "[o]", ipaAnglo = "[ɔ]", modVowel = "u", scaleDegree = "3"),
                ExerciseEvent(listOf(5), 1f, syllable = "no", vowel = "o", ipaEs = "[o]", ipaAnglo = "[ɔ]", modVowel = "u", scaleDegree = "4"),
                ExerciseEvent(listOf(7), 1f, syllable = "no", vowel = "o", ipaEs = "[o]", ipaAnglo = "[ɔ]", modVowel = "u", scaleDegree = "5"),
                ExerciseEvent(listOf(5), 1f, syllable = "no", vowel = "o", ipaEs = "[o]", ipaAnglo = "[ɔ]", modVowel = "u", scaleDegree = "4"),
                ExerciseEvent(listOf(4), 1f, syllable = "nu", vowel = "u", ipaEs = "[u]", modVowel = "u", scaleDegree = "3"),
                ExerciseEvent(listOf(2), 1f, syllable = "nu", vowel = "u", ipaEs = "[u]", modVowel = "u", scaleDegree = "2"),
                ExerciseEvent(listOf(0), 2f, syllable = "nu", vowel = "u", ipaEs = "[u]", modVowel = "u", scaleDegree = "1")
            ),
            tailBeats = 2f,
            scalePatternLabel = "1-2-3-4-5-4-3-2-1",
            defaultBpm = 90,
            descendFirst = false,
            dynamicMarking = "mf suave",
            evidenceLevel = EvidenceLevel.B
        ),
        // 7 · Fase 6: Extensión y puente (arpegio 1-3-5-8-5-3-1)
        VocalExercise(
            index = 7,
            id = "extension_octave",
            name = "Extensión en arpegio (octava)",
            phase = WarmupPhase.EXTENSION,
            category = ExerciseCategory.BRIDGE_BLEND,
            style = ExerciseStyle.LEGATO,
            goal = "Recorrer el pasaje con suavidad manteniendo la vocal estable en todo el arpegio.",
            how = "Canta 1-3-5-8-5-3-1 en «nu» sin aumentar volumen al subir hacia la octava.",
            avoid = "No grites arriba; detente si sientes cansancio o tope incómodo.",
            dirGoal = "Guiar el cruce del pasaje aligerando peso al subir.",
            dirHow = "Subir por semitono; atender avisos de zona de pasaje por cuerda.",
            dirAvoid = "Mano izquierda en descenso suave pidiendo aire ligero arriba.",
            events = listOf(
                ExerciseEvent(listOf(0), 1f, syllable = "nu", vowel = "u", ipaEs = "[u]", modVowel = "u", scaleDegree = "1"),
                ExerciseEvent(listOf(4), 1f, syllable = "nu", vowel = "u", ipaEs = "[u]", modVowel = "u", scaleDegree = "3"),
                ExerciseEvent(listOf(7), 1f, syllable = "no", vowel = "o", ipaEs = "[o]", ipaAnglo = "[ɔ]", modVowel = "u", scaleDegree = "5"),
                ExerciseEvent(listOf(12), 2f, syllable = "no", vowel = "o", ipaEs = "[o]", ipaAnglo = "[ɔ]", modVowel = "u", scaleDegree = "8"),
                ExerciseEvent(listOf(7), 1f, syllable = "nu", vowel = "u", ipaEs = "[u]", modVowel = "u", scaleDegree = "5"),
                ExerciseEvent(listOf(4), 1f, syllable = "nu", vowel = "u", ipaEs = "[u]", modVowel = "u", scaleDegree = "3"),
                ExerciseEvent(listOf(0), 2f, syllable = "nu", vowel = "u", ipaEs = "[u]", modVowel = "u", scaleDegree = "1")
            ),
            tailBeats = 3f,
            scalePatternLabel = "1-3-5-8-5-3-1",
            defaultBpm = 90,
            descendFirst = false,
            dynamicMarking = "mp–mf",
            evidenceLevel = EvidenceLevel.B,
            isExtensionPhase = true
        ),
        // 8 · Fase 6: Extensión nasal (/ŋ/)
        VocalExercise(
            index = 8,
            id = "extension_ng",
            name = "Puente suave en /ŋ/ (1‑3‑5‑3‑1)",
            phase = WarmupPhase.EXTENSION,
            category = ExerciseCategory.BRIDGE_BLEND,
            style = ExerciseStyle.LEGATO,
            goal = "Cruzar el registro medio-agudo usando resonancia nasal continua.",
            how = "Arpegio 1-3-5-3-1 en «ng» ligero manteniendo la lengua relajada.",
            avoid = "No empujes con la garganta al llegar al extremo agudo.",
            dirGoal = "Suavizar el cambio tímbrico entre pecho y voz mixta/cabeza.",
            dirHow = "Subir paso a paso respetando el tope cómodo de cada sección.",
            dirAvoid = "Gesto ligero hacia arriba con dedos relajados.",
            events = listOf(
                ExerciseEvent(listOf(0), 1f, syllable = "ng", vowel = "ng", ipaEs = "[ŋ]", scaleDegree = "1"),
                ExerciseEvent(listOf(4), 1f, syllable = "ng", vowel = "ng", ipaEs = "[ŋ]", scaleDegree = "3"),
                ExerciseEvent(listOf(7), 2f, syllable = "ng", vowel = "ng", ipaEs = "[ŋ]", scaleDegree = "5"),
                ExerciseEvent(listOf(4), 1f, syllable = "ng", vowel = "ng", ipaEs = "[ŋ]", scaleDegree = "3"),
                ExerciseEvent(listOf(0), 2f, syllable = "ng", vowel = "ng", ipaEs = "[ŋ]", scaleDegree = "1")
            ),
            tailBeats = 2f,
            scalePatternLabel = "1-3-5-3-1",
            defaultBpm = 88,
            descendFirst = false,
            dynamicMarking = "mp",
            evidenceLevel = EvidenceLevel.B,
            isExtensionPhase = true
        ),
        // 9 · Fase 7: Agilidad (legato)
        VocalExercise(
            index = 9,
            id = "agility_scale",
            name = "Agilidad (vi‑va 1‑2‑3‑4‑5)",
            phase = WarmupPhase.AGILITY,
            category = ExerciseCategory.AGILITY,
            style = ExerciseStyle.LEGATO,
            goal = "Dar movilidad a la voz y soltar la mandíbula sin perder claridad rítmica.",
            how = "Alterna «vi – va» ágil y ligero en cinco grados entre 80 y 112 ppm.",
            avoid = "No subas la barbilla ni conviertas el legato en golpes rígidos.",
            dirGoal = "Precisión rítmica y flexibilidad articular de conjunto.",
            dirHow = "Mantener pulso ligero sin pesadez en el giro superior.",
            dirAvoid = "Pulso claro con muñeca suelta marcando el compás.",
            events = listOf(
                ExerciseEvent(listOf(0), 1f, syllable = "vi", vowel = "i", ipaEs = "[vi]", scaleDegree = "1"),
                ExerciseEvent(listOf(2), 1f, syllable = "va", vowel = "a", ipaEs = "[va]", ipaAnglo = "[vɑ]", modVowel = "o", scaleDegree = "2"),
                ExerciseEvent(listOf(4), 1f, syllable = "vi", vowel = "i", ipaEs = "[vi]", scaleDegree = "3"),
                ExerciseEvent(listOf(5), 1f, syllable = "va", vowel = "a", ipaEs = "[va]", ipaAnglo = "[vɑ]", modVowel = "o", scaleDegree = "4"),
                ExerciseEvent(listOf(7), 1f, syllable = "vi", vowel = "i", ipaEs = "[vi]", scaleDegree = "5"),
                ExerciseEvent(listOf(5), 1f, syllable = "va", vowel = "a", ipaEs = "[va]", ipaAnglo = "[vɑ]", modVowel = "o", scaleDegree = "4"),
                ExerciseEvent(listOf(4), 1f, syllable = "vi", vowel = "i", ipaEs = "[vi]", scaleDegree = "3"),
                ExerciseEvent(listOf(2), 1f, syllable = "va", vowel = "a", ipaEs = "[va]", ipaAnglo = "[vɑ]", modVowel = "o", scaleDegree = "2"),
                ExerciseEvent(listOf(0), 2f, syllable = "vi", vowel = "i", ipaEs = "[vi]", scaleDegree = "1")
            ),
            tailBeats = 2f,
            scalePatternLabel = "1-2-3-4-5-4-3-2-1",
            defaultBpm = 100,
            descendFirst = false,
            dynamicMarking = "mf",
            evidenceLevel = EvidenceLevel.C
        ),
        // 10 · Fase 7: Agilidad (staccato suave)
        VocalExercise(
            index = 10,
            id = "agility_staccato",
            name = "Staccato suave (ha‑ha)",
            phase = WarmupPhase.AGILITY,
            category = ExerciseCategory.AGILITY,
            style = ExerciseStyle.STACCATO,
            goal = "Practicar precisión rítmica y rebote elástico sin presión laríngea.",
            how = "Sílabas cortas y suaves («ha») dejando entrar aire natural entre frases.",
            avoid = "No cierres la garganta entre notas ni empujes volumen.",
            dirGoal = "Coordinar ataques ligeros y sueltos en todo el coro.",
            dirHow = "Pedir dinámica ligera; el staccato debe sentirse elástico, nunca brusco.",
            dirAvoid = "Rebotes pequeños con la punta de los dedos.",
            events = listOf(
                ExerciseEvent(listOf(0), 1f, 0.38f, "ha", "a", "[ha]", ipaAnglo = "[hɑ]", scaleDegree = "1"),
                ExerciseEvent(listOf(4), 1f, 0.38f, "ha", "a", "[ha]", ipaAnglo = "[hɑ]", scaleDegree = "3"),
                ExerciseEvent(listOf(7), 1f, 0.38f, "ha", "a", "[ha]", ipaAnglo = "[hɑ]", scaleDegree = "5"),
                ExerciseEvent(listOf(4), 1f, 0.38f, "ha", "a", "[ha]", ipaAnglo = "[hɑ]", scaleDegree = "3"),
                ExerciseEvent(listOf(0), 1f, 0.55f, "ha", "a", "[ha]", ipaAnglo = "[hɑ]", scaleDegree = "1")
            ),
            tailBeats = 3f,
            scalePatternLabel = "1-3-5-3-1",
            defaultBpm = 100,
            descendFirst = false,
            dynamicMarking = "mp",
            evidenceLevel = EvidenceLevel.C
        ),
        // 11 · Fase 8: Unificación (5 vocales puras)
        VocalExercise(
            index = 11,
            id = "unification_vowels",
            name = "Unificación vocal [u i e a o]",
            phase = WarmupPhase.UNIFICATION,
            category = ExerciseCategory.BRIDGE_BLEND,
            style = ExerciseStyle.SUSTAIN,
            goal = "Unificar la forma de las cinco vocales puras entre todas las cuerdas del coro.",
            how = "Canta «u – i – e – a – o» en una misma altura o en cinco grados sin ensanchar.",
            avoid = "No abras demasiado la «a» ni pierdas foco al pasar de «u» a «i».",
            dirGoal = "Empastar el color vocálico entre cuerdas manteniendo afinación estable.",
            dirHow = "Pedir transición limpia sin mover en exceso los labios entre «u» e «i».",
            dirAvoid = "Brazos sostenidos pidiendo homogeneidad tímbrica.",
            events = listOf(
                ExerciseEvent(listOf(0), 1.5f, syllable = "u", vowel = "u", ipaEs = "[u]", ipaAnglo = "/u/", scaleDegree = "1"),
                ExerciseEvent(listOf(2), 1.5f, syllable = "i", vowel = "i", ipaEs = "[i]", ipaAnglo = "/i/", scaleDegree = "2"),
                ExerciseEvent(listOf(4), 1.5f, syllable = "e", vowel = "e", ipaEs = "[e]", ipaAnglo = "/ɛ/", scaleDegree = "3"),
                ExerciseEvent(listOf(5), 1.5f, syllable = "a", vowel = "a", ipaEs = "[a]", ipaAnglo = "/ɑ/", modVowel = "o", scaleDegree = "4"),
                ExerciseEvent(listOf(7), 2.0f, syllable = "o", vowel = "o", ipaEs = "[o]", ipaAnglo = "/ɔ/", modVowel = "u", scaleDegree = "5")
            ),
            tailBeats = 2f,
            scalePatternLabel = "1-2-3-4-5",
            defaultBpm = 76,
            descendFirst = false,
            dynamicMarking = "mp–mf",
            evidenceLevel = EvidenceLevel.B
        ),
        // 12 · Fase 8: Unificación coral en acorde
        VocalExercise(
            index = 12,
            id = "unification_chord",
            name = "Empaste coral (1‑3‑5)",
            phase = WarmupPhase.UNIFICATION,
            category = ExerciseCategory.BRIDGE_BLEND,
            style = ExerciseStyle.SUSTAIN,
            goal = "Ajustar la afinación grupal escuchando la tercera mayor y menor dentro del acorde.",
            how = "Sostén a volumen piano: 1 → 3ª M → 5ª → 3ª m → 1 escuchando al resto del coro.",
            avoid = "Canta por debajo del volumen del piano para mezclar con la cuerda.",
            dirGoal = "Afinación y escucha vertical en dinámica piano (p).",
            dirHow = "Revisar balance de tercera mayor y estabilidad del centro tonal.",
            dirAvoid = "Gesto contenido indicando escucha entre secciones.",
            events = listOf(
                ExerciseEvent(listOf(0), 2f, syllable = "u", vowel = "u", ipaEs = "[u]", ipaAnglo = "/u/", scaleDegree = "1"),
                ExerciseEvent(listOf(4), 2f, syllable = "o", vowel = "o", ipaEs = "[o]", ipaAnglo = "/ɔ/", scaleDegree = "3"),
                ExerciseEvent(listOf(7), 2f, syllable = "a", vowel = "a", ipaEs = "[a]", ipaAnglo = "/ɑ/", scaleDegree = "5"),
                ExerciseEvent(listOf(3), 2f, syllable = "o", vowel = "o", ipaEs = "[o]", ipaAnglo = "/ɔ/", scaleDegree = "♭3"),
                ExerciseEvent(listOf(0), 2f, syllable = "m", vowel = "m", ipaEs = "[m]", ipaAnglo = "/m/", scaleDegree = "1")
            ),
            tailBeats = 2f,
            scalePatternLabel = "1-3-5-♭3-1",
            defaultBpm = 74,
            descendFirst = false,
            dynamicMarking = "p",
            evidenceLevel = EvidenceLevel.A
        ),
        // 13 · Fase 9: Enfriamiento
        VocalExercise(
            index = 13,
            id = "cooldown_hum",
            name = "Enfriamiento (hum descendente)",
            phase = WarmupPhase.COOLDOWN,
            category = ExerciseCategory.BRIDGE_BLEND,
            style = ExerciseStyle.LEGATO,
            goal = "Regresar progresivamente a una emisión tranquila y cercana a la voz hablada.",
            how = "Desciende suave en tercera o quinta sobre /m/ muy ligero al cerrar el ensayo.",
            avoid = "No sostengas notas agudas ni cantes fuerte en el cierre.",
            dirGoal = "Descanso gradual de la voz tras ensayos exigentes.",
            dirHow = "Tercera o quinta descendente a volumen muy suave.",
            dirAvoid = "Palma bajando despacio marcando calma.",
            events = listOf(
                ExerciseEvent(listOf(7), 1.5f, syllable = "mmm", vowel = "m", ipaEs = "[m]", scaleDegree = "5"),
                ExerciseEvent(listOf(4), 1.5f, syllable = "mmm", vowel = "m", ipaEs = "[m]", scaleDegree = "3"),
                ExerciseEvent(listOf(0), 2.5f, syllable = "mmm", vowel = "m", ipaEs = "[m]", scaleDegree = "1")
            ),
            tailBeats = 2f,
            scalePatternLabel = "5-3-1",
            defaultBpm = 76,
            descendFirst = true,
            dynamicMarking = "p",
            evidenceLevel = EvidenceLevel.B
        )
    )

    val routines = listOf(
        VocalRoutine(
            id = "cal_10",
            name = "Calentamiento coral de 10 minutos",
            accentColor = Color(0xFF8F5400),
            description = "Secuencia completa de nueve fases con progresión progresiva de altura: postura, aire, SOVT, inicio, resonancia, puente, agilidad, unificación y cierre.",
            tags = listOf("9 fases", "~12 min", "Progresión amplia"),
            steps = listOf(
                RoutineStep(0, 72, 1, SweepDirection.UP_DOWN, "Cuerpo y alineación", durationSecOverride = 35),
                RoutineStep(1, 72, 1, SweepDirection.UP_DOWN, "Respiración y control de aire", durationSecOverride = 45),
                RoutineStep(2, 90, 9, SweepDirection.UP_DOWN, "Encendido SOVT", durationSecOverride = 75),
                RoutineStep(4, 84, 7, SweepDirection.UP_DOWN, "Inicio del sonido", durationSecOverride = 60),
                RoutineStep(5, 90, 11, SweepDirection.UP_DOWN, "Resonancia", durationSecOverride = 90),
                RoutineStep(7, 92, 11, SweepDirection.UP_DOWN, "Extensión y puente", durationSecOverride = 90),
                RoutineStep(9, 102, 9, SweepDirection.UP_DOWN, "Agilidad", durationSecOverride = 75),
                RoutineStep(11, 78, 7, SweepDirection.UP_DOWN, "Unificación", durationSecOverride = 75),
                RoutineStep(13, 76, 5, SweepDirection.DOWN, "Enfriamiento", durationSecOverride = 35)
            )
        ),
        VocalRoutine(
            id = "cal_5",
            name = "Calentamiento breve de 5 minutos",
            accentColor = Color(0xFF8F5400),
            description = "Estructura rápida esencial con progresión de rango para ensayos con poco tiempo.",
            tags = listOf("5 fases", "~6 min", "Esencial"),
            steps = listOf(
                RoutineStep(0, 72, 1, SweepDirection.UP_DOWN, "Cuerpo y alineación", durationSecOverride = 25),
                RoutineStep(1, 72, 1, SweepDirection.UP_DOWN, "Respiración", durationSecOverride = 30),
                RoutineStep(2, 90, 9, SweepDirection.UP_DOWN, "Encendido SOVT", durationSecOverride = 60),
                RoutineStep(5, 90, 9, SweepDirection.UP_DOWN, "Resonancia", durationSecOverride = 60),
                RoutineStep(11, 80, 7, SweepDirection.UP_DOWN, "Unificación", durationSecOverride = 60)
            )
        ),
        VocalRoutine(
            id = "exp",
            name = "Activación rápida SOVT",
            accentColor = Color(0xFF8F5400),
            description = "Encendido SOVT, resonancia frontal y agilidad ligera con recorrido ascendente y descendente completo.",
            tags = listOf("3 fases", "Progresión amplia"),
            steps = listOf(
                RoutineStep(2, 90, 9, SweepDirection.UP_DOWN, "Encendido SOVT"),
                RoutineStep(5, 90, 11, SweepDirection.UP_DOWN, "Resonancia"),
                RoutineStep(9, 100, 9, SweepDirection.UP_DOWN, "Agilidad")
            )
        ),
        VocalRoutine(
            id = "con",
            name = "Preparación de concierto",
            accentColor = Color(0xFF8F5400),
            description = "Recorrido completo con staccato elástico, extensión de pasaje y empaste armónico.",
            tags = listOf("5 fases", "Empaste"),
            steps = listOf(
                RoutineStep(2, 88, 9, SweepDirection.UP_DOWN, "Encendido SOVT"),
                RoutineStep(11, 84, 9, SweepDirection.UP_DOWN, "Unificación vocal"),
                RoutineStep(10, 104, 9, SweepDirection.UP_DOWN, "Agilidad staccato"),
                RoutineStep(7, 92, 11, SweepDirection.UP_DOWN, "Extensión y puente"),
                RoutineStep(12, 76, 7, SweepDirection.UP_DOWN, "Empaste armónico")
            )
        ),
        VocalRoutine(
            id = "car",
            name = "Camino al ensayo (baja carga)",
            accentColor = Color(0xFF8F5400),
            description = "Trabajo semiocluido y vocales altas en rango progresivo sin sobrecarga.",
            tags = listOf("SOVT", "Registro medio"),
            steps = listOf(
                RoutineStep(2, 88, 11, SweepDirection.UP_DOWN, "Encendido SOVT"),
                RoutineStep(3, 88, 9, SweepDirection.UP_DOWN, "Fricativa sonora"),
                RoutineStep(6, 90, 11, SweepDirection.UP_DOWN, "Resonancia en /o/ y /u/")
            )
        ),
        VocalRoutine(
            id = "agi",
            name = "Agilidad y cruce de pasaje",
            accentColor = Color(0xFF8F5400),
            description = "Movilidad articular y cruce progresivo hacia voz mixta y cabeza.",
            tags = listOf("Agilidad", "Pasaje"),
            steps = listOf(
                RoutineStep(10, 104, 9, SweepDirection.UP_DOWN, "Staccato suave"),
                RoutineStep(9, 102, 11, SweepDirection.UP_DOWN, "Escala vi-va"),
                RoutineStep(7, 92, 11, SweepDirection.UP_DOWN, "Extensión en arpegio")
            )
        )
    )

    private data class ProfileTarget(
        val name: String,
        val role: UserRole,
        val satbIndex: Int,
        val lo: Int,
        val comfort: Int,
        val hi: Int
    )

    private val profileTargets = listOf(
        ProfileTarget("Bajo profundo", UserRole.BASS, 0, 39, 49, 64),
        ProfileTarget("Barítono", UserRole.BASS, 0, 43, 53, 67),
        ProfileTarget("Tenor", UserRole.TENOR, 1, 48, 57, 69),
        ProfileTarget("Contralto", UserRole.MEZZO, 2, 52, 60, 74),
        ProfileTarget("Mezzosoprano", UserRole.MEZZO, 2, 56, 64, 78),
        ProfileTarget("Soprano", UserRole.SOPRANO, 3, 60, 68, 82)
    )

    fun classifyVoice(lo: Int, comf: Int, hi: Int): VoiceClassification {
        var best = profileTargets.first()
        var bestErr = Double.MAX_VALUE
        for (p in profileTargets) {
            val err = 0.45 * kotlin.math.abs(lo - p.lo) +
                0.40 * kotlin.math.abs(comf - p.comfort) +
                0.15 * kotlin.math.abs(hi - p.hi)
            if (err < bestErr) {
                bestErr = err
                best = p
            }
        }
        return VoiceClassification(best.name, best.role, best.satbIndex)
    }
}
