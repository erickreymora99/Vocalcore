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

enum class UserRole(val key: String, val label: String) {
    SOLO("solo", "Coralista (General)"),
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

enum class ChordQuality(
    val shortLabel: String,
    val label: String,
    val intervals: IntArray
) {
    MAJOR("Maj", "Mayor", intArrayOf(0, 7, 16, 12)),
    MINOR("min", "Menor", intArrayOf(0, 7, 15, 12)),
    DOM7("7", "Séptima", intArrayOf(0, 10, 16, 12)),
    MAJ7("Maj7", "Mayor 7ª", intArrayOf(0, 11, 16, 12)),
    SUS4("sus4", "Sus4", intArrayOf(0, 7, 17, 12)),
    DIM("dim", "Disminuido", intArrayOf(0, 6, 15, 12)),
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
    BRIDGE_BLEND("Puente y empaste")
}

enum class VoiceZoneStatus { OK, LOW_BRIDGE, HIGH_BRIDGE, OUT }

enum class VocalRegister(val label: String, val tip: String) {
    CHEST_LOW("Pecho grave", "Resonancia costal cálida, laringe relajada, cero empuje"),
    CHEST_MID("Centro / Pecho", "Emisión natural y proyectada en la máscara frontal"),
    MIXED("Voz mixta", "Equilibrio TA/CT · aligera el peso preparando el puente"),
    PASSAGGIO("Passaggio (Puente)", "Cobertura vocal (/u/–/o/), mandíbula suelta y aire continuo"),
    HEAD("Voz de cabeza", "Sonido flotado, espacio vertical y aire ágil sin presión"),
    OUT_OF_RANGE("Extensión límite", "Usa «+ Puente» solo con técnica ligera")
}

enum class AlertLevel { INFO, ENTER, WARN, STOP }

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
    val syllable: String
)

data class VocalExercise(
    val index: Int,
    val name: String,
    val category: ExerciseCategory,
    val style: ExerciseStyle,
    val goal: String,
    val how: String,
    val avoid: String,
    val dirGoal: String,
    val dirHow: String,
    val dirAvoid: String,
    val events: List<ExerciseEvent>,
    val tailBeats: Float = 2f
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
    val label: String
)

data class VocalRoutine(
    val id: String,
    val name: String,
    val accentColor: Color,
    val description: String,
    val tags: List<String>,
    val steps: List<RoutineStep>
) {
    fun estimatedMinutes(exercises: List<VocalExercise>): Int {
        var sec = 30.0
        for (st in steps) {
            val patB = exercises[st.exerciseIndex].let { it.totalBeats + it.tailBeats }
            sec += st.steps * (4.0 + patB) * (60.0 / st.bpm)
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

    // Classic 5-limit + septimal pure ratios relative to chord/tonal root
    private val JUST_RATIOS = doubleArrayOf(
        1.0,        // Unison
        16.0 / 15.0,// m2
        9.0 / 8.0,  // M2
        6.0 / 5.0,  // m3
        5.0 / 4.0,  // M3
        4.0 / 3.0,  // P4
        45.0 / 32.0,// tritone
        3.0 / 2.0,  // P5
        8.0 / 5.0,  // m6
        5.0 / 3.0,  // M6
        7.0 / 4.0,  // harmonic m7 (pure choral dominant 7th)
        15.0 / 8.0  // M7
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
            routine.steps.take(8).forEach { st ->
                arr.put(
                    JSONObject().apply {
                        put("e", st.exerciseIndex)
                        put("b", st.bpm)
                        put("s", st.steps)
                        put("m", st.mode.key)
                        put("l", st.label.take(48))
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
            for (i in 0 until arr.length().coerceAtMost(8)) {
                val item = arr.optJSONObject(i) ?: continue
                val exIdx = item.optInt("e", 0).coerceIn(0, ChoralCatalog.exercises.lastIndex)
                val bpm = item.optInt("b", 92).coerceIn(56, 152)
                val count = item.optInt("s", 6).coerceIn(2, 14)
                val mode = SweepDirection.fromKey(item.optString("m"))
                val label = item.optString("l").ifBlank { ChoralCatalog.exercises[exIdx].name }.take(48)
                steps.add(RoutineStep(exIdx, bpm, count, mode, label))
            }
            if (steps.isEmpty()) return null
            ImportedRoutine(name, desc, steps)
        } catch (_: Throwable) {
            null
        }
    }
}

object ChoralCatalog {
    val defaultVoices = listOf(
        VoicePart(
            index = 0,
            shortName = "Bajos",
            fullName = "Barítonos / Bajos",
            loComfort = 43, hiComfort = 61,
            loFull = 38, hiFull = 65,
            shift = 0,
            lowBridgeMsg = "Bajo profundo (Pecho grave): aire ligero y resonancia frontal sin hundir la barbilla",
            highBridgeMsg = "Barítono (Passaggio agudo): aligera el peso de pecho al subir por Re4"
        ),
        VoicePart(
            index = 1,
            shortName = "Tenor",
            fullName = "Tenores",
            loComfort = 47, hiComfort = 65,
            loFull = 45, hiFull = 69,
            shift = 0,
            lowBridgeMsg = "Tenor (Pecho grave): sonido cálido adelante sin presionar la laringe",
            highBridgeMsg = "Tenor (Passaggio agudo): redondea hacia /u/–/o/, cero empuje"
        ),
        VoicePart(
            index = 2,
            shortName = "Mezzo",
            fullName = "Mezzos / Contraltos",
            loComfort = 55, hiComfort = 73,
            loFull = 52, hiFull = 77,
            shift = 12,
            lowBridgeMsg = "Contralto (Pecho grave): pecho ligero y brillante en la máscara",
            highBridgeMsg = "Mezzosoprano (Passaggio agudo): mezcla ligera arriba; contraltos sin tensión"
        ),
        VoicePart(
            index = 3,
            shortName = "Sopra.",
            fullName = "Sopranos",
            loComfort = 60, hiComfort = 77,
            loFull = 57, hiFull = 84,
            shift = 12,
            lowBridgeMsg = "Soprano (Registro grave): entrada suave en pecho ligero / mezcla",
            highBridgeMsg = "Soprano (Passaggio agudo): boca vertical, aire ágil, cero tensión"
        )
    )

    val exercises = listOf(
        VocalExercise(
            index = 0,
            name = "1 · Encendido (brrr)",
            category = ExerciseCategory.SOVT,
            style = ExerciseStyle.LEGATO,
            goal = "Despertar las cuerdas sin choque bajando desde tu centro cómodo.",
            how = "Haz vibrar los labios («brrr»). Si te cuesta, apoya dos dedos en las mejillas o usa «vvv».",
            avoid = "No empujes aire en exceso ni aprietes el cuello al bajar.",
            dirGoal = "Aire fluido en 2 tiempos con labios sueltos («brrr» o «vvv»).",
            dirHow = "Vigilar hombros relajados y que nadie empuje volumen abajo.",
            dirAvoid = "Gesto amplio descendente, sin golpes rígidos.",
            events = listOf(
                ExerciseEvent(listOf(7), 1f, syllable = "BRRR"),
                ExerciseEvent(listOf(5), 1f, syllable = "BRRR"),
                ExerciseEvent(listOf(4), 1f, syllable = "BRRR"),
                ExerciseEvent(listOf(2), 1f, syllable = "BRRR"),
                ExerciseEvent(listOf(0), 2f, syllable = "BRRR")
            ),
            tailBeats = 2f
        ),
        VocalExercise(
            index = 1,
            name = "2 · Resonancia (ming‑oh)",
            category = ExerciseCategory.RESONANCE,
            style = ExerciseStyle.LEGATO,
            goal = "Conectar la vibración nasal frontal con una vocal abierta y redonda.",
            how = "Empieza en «ming» sintiendo cosquilleo nasal y abre suave hacia «oh» sin mover la lengua.",
            avoid = "Evita que el sonido caiga hacia la garganta al abrir.",
            dirGoal = "Mantener la colocación frontal de «ming» al abrir a «oh».",
            dirHow = "Escuchar que Mezzos y Bajos no oscurezcan demasiado la «oh».",
            dirAvoid = "Gesto hacia adelante proyectando en la máscara.",
            events = listOf(
                ExerciseEvent(listOf(0), 1f, syllable = "MING"),
                ExerciseEvent(listOf(2), 1f, syllable = "OH"),
                ExerciseEvent(listOf(4), 1f, syllable = "MING"),
                ExerciseEvent(listOf(2), 1f, syllable = "OH"),
                ExerciseEvent(listOf(0), 2f, syllable = "MING")
            ),
            tailBeats = 2f
        ),
        VocalExercise(
            index = 2,
            name = "3 · Vocales (uu‑oo‑aa)",
            category = ExerciseCategory.RESONANCE,
            style = ExerciseStyle.SUSTAIN,
            goal = "Unificar el color de todo el coro al pasar de vocal cerrada a abierta.",
            how = "Canta ligado «uu – oo – aa – oo – uu» manteniendo espacio vertical por dentro.",
            avoid = "No abras la sonrisa de lado en la «aa».",
            dirGoal = "Buscar un color de coro homogéneo en todas las cuerdas.",
            dirHow = "Corregir si la «aa» suena plana o abierta en exceso.",
            dirAvoid = "Brazos sostenidos indicando línea larga y continua.",
            events = listOf(
                ExerciseEvent(listOf(0), 1.5f, syllable = "UU"),
                ExerciseEvent(listOf(4), 1.5f, syllable = "OO"),
                ExerciseEvent(listOf(7), 1.5f, syllable = "AA"),
                ExerciseEvent(listOf(4), 1.5f, syllable = "OO"),
                ExerciseEvent(listOf(0), 2f, syllable = "UU")
            ),
            tailBeats = 2f
        ),
        VocalExercise(
            index = 3,
            name = "4 · Staccato (ha‑ha)",
            category = ExerciseCategory.AGILITY,
            style = ExerciseStyle.STACCATO,
            goal = "Activar el cierre elástico de las cuerdas y la agilidad del diafragma.",
            how = "Sílabas cortas y elásticas («ha-ha-ha») dejando entrar aire suave entre notas.",
            avoid = "No cortes el aire cerrando la garganta con golpes duros.",
            dirGoal = "Rebote abdominal ligero («ha-ha-ha») como risa silenciosa.",
            dirHow = "Cuidar que todo el coro ataque y suelte al mismo tiempo.",
            dirAvoid = "Gesto corto de muñeca marcando cada ataque.",
            events = listOf(
                ExerciseEvent(listOf(0), 1f, 0.38f, "HA"),
                ExerciseEvent(listOf(4), 1f, 0.38f, "HA"),
                ExerciseEvent(listOf(7), 1f, 0.38f, "HA"),
                ExerciseEvent(listOf(4), 1f, 0.38f, "HA"),
                ExerciseEvent(listOf(0), 1f, 0.55f, "HA")
            ),
            tailBeats = 3f
        ),
        VocalExercise(
            index = 4,
            name = "5 · Agilidad (vi‑va)",
            category = ExerciseCategory.AGILITY,
            style = ExerciseStyle.LEGATO,
            goal = "Soltar la mandíbula manteniendo la voz adelantada en la máscara.",
            how = "Usa la «v» para proyectar adelante en toda la escala: «vi‑va‑vi‑va».",
            avoid = "No tenses la mandíbula ni subas la barbilla arriba.",
            dirGoal = "Dicción ágil en la «v» y mandíbula suelta en la «a».",
            dirHow = "Vigilar que no suban la barbilla al llegar al 5º grado.",
            dirAvoid = "Pulso claro y ágil hacia el centro de la frase.",
            events = listOf(
                ExerciseEvent(listOf(0), 1f, syllable = "VI"),
                ExerciseEvent(listOf(2), 1f, syllable = "VA"),
                ExerciseEvent(listOf(4), 1f, syllable = "VI"),
                ExerciseEvent(listOf(5), 1f, syllable = "VA"),
                ExerciseEvent(listOf(7), 1f, syllable = "VI"),
                ExerciseEvent(listOf(5), 1f, syllable = "VA"),
                ExerciseEvent(listOf(4), 1f, syllable = "VI"),
                ExerciseEvent(listOf(2), 1f, syllable = "VA"),
                ExerciseEvent(listOf(0), 2f, syllable = "VI")
            ),
            tailBeats = 2f
        ),
        VocalExercise(
            index = 5,
            name = "6 · Octava suave (/u/)",
            category = ExerciseCategory.BRIDGE_BLEND,
            style = ExerciseStyle.LEGATO,
            goal = "Unir pecho y cabeza sin quiebre brusco al subir la octava.",
            how = "Aligera el volumen al saltar arriba con «nu» suave hacia arriba.",
            avoid = "Nunca grites ni arrastres peso de pecho al agudo.",
            dirGoal = "Pedir al coro aligerar volumen al subir (voz de cabeza / CT).",
            dirHow = "Atender avisos de Puente; nadie debe gritar arriba.",
            dirAvoid = "Mano izquierda pidiendo suavidad arriba.",
            events = listOf(
                ExerciseEvent(listOf(0), 1f, syllable = "NU"),
                ExerciseEvent(listOf(4), 1f, syllable = "NU"),
                ExerciseEvent(listOf(7), 1f, syllable = "NU"),
                ExerciseEvent(listOf(12), 2f, syllable = "NO"),
                ExerciseEvent(listOf(7), 1f, syllable = "NU"),
                ExerciseEvent(listOf(4), 1f, syllable = "NU"),
                ExerciseEvent(listOf(0), 2f, syllable = "NU")
            ),
            tailBeats = 3f
        ),
        VocalExercise(
            index = 6,
            name = "7 · Empaste coral (1‑3‑5)",
            category = ExerciseCategory.BRIDGE_BLEND,
            style = ExerciseStyle.SUSTAIN,
            goal = "Afinar 3ª mayor y menor dentro de la armonía coral.",
            how = "Escucha el piano y ajusta lento en 1 → 3ª M → 5ª → 3ª m → 1.",
            avoid = "No cantes fuerte; funde tu timbre con el acorde.",
            dirGoal = "Volumen piano (p) para escuchar la afinación justa.",
            dirHow = "Vigilar afinación de la 3ª Mayor frente a la 3ª menor.",
            dirAvoid = "Dirección contenida pidiendo escucha activa.",
            events = listOf(
                ExerciseEvent(listOf(0), 2f, syllable = "UU"),
                ExerciseEvent(listOf(4), 2f, syllable = "OO"),
                ExerciseEvent(listOf(7), 2f, syllable = "AA"),
                ExerciseEvent(listOf(3), 2f, syllable = "OO"),
                ExerciseEvent(listOf(0), 2f, syllable = "MM")
            ),
            tailBeats = 2f
        ),
        VocalExercise(
            index = 7,
            name = "8 · Lengua suelta (rrr)",
            category = ExerciseCategory.SOVT,
            style = ExerciseStyle.LEGATO,
            goal = "Liberar lengua y mandíbula con vibración semiocluida.",
            how = "Haz vibrar la punta de la lengua («rrr») contra el paladar.",
            avoid = "Si te cuesta o tensas el cuello, cambia a «brrr» de labios.",
            dirGoal = "Pedir vibración ligera de lengua sin empujar garganta.",
            dirHow = "Vigilar mandíbula relajada al subir.",
            dirAvoid = "Gesto suave pidiendo ligereza.",
            events = listOf(
                ExerciseEvent(listOf(0), 1f, syllable = "RRR"),
                ExerciseEvent(listOf(4), 1f, syllable = "RRR"),
                ExerciseEvent(listOf(7), 1f, syllable = "RRR"),
                ExerciseEvent(listOf(4), 1f, syllable = "RRR"),
                ExerciseEvent(listOf(0), 2f, syllable = "RRR")
            ),
            tailBeats = 2f
        ),
        VocalExercise(
            index = 8,
            name = "9 · Cruce de puente (ng)",
            category = ExerciseCategory.BRIDGE_BLEND,
            style = ExerciseStyle.LEGATO,
            goal = "Cruzar el passaggio suavemente usando resonancia nasal.",
            how = "Desliza en «ng» hacia la octava y vuelve bajando volumen arriba.",
            avoid = "No aumentes el volumen en la nota aguda.",
            dirGoal = "Explicar que el puente se cruza aligerando el aire.",
            dirHow = "Escuchar transición uniforme sin quiebres bruscos.",
            dirAvoid = "Gesto ascendente ligero y redondo.",
            events = listOf(
                ExerciseEvent(listOf(0), 1f, syllable = "NG"),
                ExerciseEvent(listOf(7), 1f, syllable = "NG"),
                ExerciseEvent(listOf(12), 2f, syllable = "NG"),
                ExerciseEvent(listOf(7), 1f, syllable = "NG"),
                ExerciseEvent(listOf(0), 2f, syllable = "NG")
            ),
            tailBeats = 3f
        ),
        VocalExercise(
            index = 9,
            name = "10 · Vocal redonda (ah‑oh)",
            category = ExerciseCategory.RESONANCE,
            style = ExerciseStyle.LEGATO,
            goal = "Redondear la vocal al subir para evitar voz plana o abierta.",
            how = "Empieza en «ah» y redondea gradualmente a «oh» al subir.",
            avoid = "No abras la boca horizontalmente en el agudo.",
            dirGoal = "Color redondo y cubierto al acercarse al puente agudo.",
            dirHow = "Vigilar especialmente Mezzos y Tenores en el 5º grado.",
            dirAvoid = "Gesto circular indicando redondez vocal.",
            events = listOf(
                ExerciseEvent(listOf(0), 1f, syllable = "AH"),
                ExerciseEvent(listOf(2), 1f, syllable = "AH"),
                ExerciseEvent(listOf(4), 1f, syllable = "OH"),
                ExerciseEvent(listOf(5), 1f, syllable = "OH"),
                ExerciseEvent(listOf(7), 1f, syllable = "OH"),
                ExerciseEvent(listOf(5), 1f, syllable = "OH"),
                ExerciseEvent(listOf(4), 1f, syllable = "OH"),
                ExerciseEvent(listOf(2), 1f, syllable = "AH"),
                ExerciseEvent(listOf(0), 2f, syllable = "AH")
            ),
            tailBeats = 2f
        ),
        VocalExercise(
            index = 10,
            name = "11 · Regulación de aire",
            category = ExerciseCategory.AGILITY,
            style = ExerciseStyle.SUSTAIN,
            goal = "Controlar el flujo constante en notas largas sin desafinar.",
            how = "Sostén cada nota regulando de suave a medio manteniendo la afinación.",
            avoid = "No aprietes el abdomen al bajar el volumen.",
            dirGoal = "Pedir apoyo constante para que no baje la afinación al hacer piano.",
            dirHow = "Escuchar estabilidad del centro tonal en notas largas.",
            dirAvoid = "Brazos amplios regulando el aire.",
            events = listOf(
                ExerciseEvent(listOf(0), 3f, syllable = "UU"),
                ExerciseEvent(listOf(4), 3f, syllable = "OO"),
                ExerciseEvent(listOf(7), 3f, syllable = "UU"),
                ExerciseEvent(listOf(4), 3f, syllable = "OO"),
                ExerciseEvent(listOf(0), 4f, syllable = "UU")
            ),
            tailBeats = 3f
        )
    )

    val routines = listOf(
        VocalRoutine(
            id = "exp",
            name = "Calentamiento rápido",
            accentColor = Color(0xFF5B9BFF),
            description = "Encendido SOVT, resonancia y agilidad recorriendo zona media, aguda y grave.",
            tags = listOf("SOVT", "Resonancia", "Agilidad"),
            steps = listOf(
                RoutineStep(0, 88, 9, SweepDirection.UP_DOWN, "1. Encendido (brrr)"),
                RoutineStep(1, 92, 9, SweepDirection.UP_DOWN, "2. Resonancia (ming-oh)"),
                RoutineStep(4, 98, 9, SweepDirection.UP_DOWN, "3. Agilidad (vi-va)")
            )
        ),
        VocalRoutine(
            id = "con",
            name = "Ensayo completo / Concierto",
            accentColor = Color(0xFF3EE0A5),
            description = "Secuencia coral completa: SOVT, registros, agilidad, puente y empaste SATB.",
            tags = listOf("Completo", "5 Fases", "Empaste"),
            steps = listOf(
                RoutineStep(0, 86, 9, SweepDirection.UP_DOWN, "1. SOVT descendente"),
                RoutineStep(2, 88, 9, SweepDirection.UP_DOWN, "2. Unificación vocal"),
                RoutineStep(3, 104, 9, SweepDirection.UP_DOWN, "3. Staccato diafragma"),
                RoutineStep(5, 92, 9, SweepDirection.UP_DOWN, "4. Octava suave"),
                RoutineStep(6, 74, 7, SweepDirection.UP_DOWN, "5. Empaste coral")
            )
        ),
        VocalRoutine(
            id = "car",
            name = "Camino al ensayo (SOVT)",
            accentColor = Color(0xFFE87E96),
            description = "Ejercicios semiocluidos seguros recorriendo todo el registro medio y grave.",
            tags = listOf("Sin fatiga", "Registro medio"),
            steps = listOf(
                RoutineStep(0, 88, 11, SweepDirection.UP_DOWN, "1. Labios (brrr)"),
                RoutineStep(1, 90, 11, SweepDirection.UP_DOWN, "2. Resonancia (ming-oh)"),
                RoutineStep(2, 90, 9, SweepDirection.UP_DOWN, "3. Vocales puras")
            )
        ),
        VocalRoutine(
            id = "agi",
            name = "Agilidad y cruce de puente",
            accentColor = Color(0xFFF0C06E),
            description = "Diafragma elástico y transición ligera por el passaggio agudo y grave.",
            tags = listOf("Staccato", "Passaggio"),
            steps = listOf(
                RoutineStep(3, 110, 11, SweepDirection.UP_DOWN, "1. Staccato ligero"),
                RoutineStep(4, 106, 9, SweepDirection.UP_DOWN, "2. Escala vi-va"),
                RoutineStep(5, 96, 9, SweepDirection.UP_DOWN, "3. Octava en /u/")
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
        ProfileTarget("Contralto verdadera", UserRole.MEZZO, 2, 52, 60, 74),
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
