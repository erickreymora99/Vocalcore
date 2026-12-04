package com.example.data.local

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.model.ChoralCatalog
import com.example.model.EvidenceLevel
import com.example.model.ExerciseCategory
import com.example.model.ExerciseEvent
import com.example.model.ExerciseStyle
import com.example.model.RoutineStep
import com.example.model.SweepDirection
import com.example.model.VocalExercise
import com.example.model.VocalRoutine
import com.example.model.WarmupPhase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Entity(tableName = "session_history")
data class SessionRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long,
    val exerciseName: String,
    val routineName: String?,
    val durationSec: Int,
    val accuracyPct: Int?,
    val roleName: String,
    val rootNoteName: String
)

@Entity(tableName = "custom_routines")
data class CustomRoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val accentArgb: Long,
    val stepsEncoded: String,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_patterns")
data class CustomPatternEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val scalePatternLabel: String,
    val eventsEncoded: String,
    val defaultBpm: Int,
    val styleName: String,
    val descendFirst: Boolean,
    val createdAtMs: Long = System.currentTimeMillis()
)

@Entity(tableName = "progress_milestones")
data class ProgressMilestoneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long,
    val kind: String, // "BREATH", "RANGE", "ACCURACY"
    val title: String,
    val metricValue: Int,
    val detailText: String
)

@Dao
interface SessionHistoryDao {
    @Query("SELECT * FROM session_history ORDER BY timestampMs DESC LIMIT :limit")
    fun observeRecentSessions(limit: Int = 30): Flow<List<SessionRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(record: SessionRecordEntity)

    @Query("DELETE FROM session_history")
    suspend fun clearAll()
}

@Dao
interface CustomRoutineDao {
    @Query("SELECT * FROM custom_routines ORDER BY createdAtMs DESC")
    fun observeCustomRoutines(): Flow<List<CustomRoutineEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutine(routine: CustomRoutineEntity): Long

    @Query("DELETE FROM custom_routines WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface CustomPatternDao {
    @Query("SELECT * FROM custom_patterns ORDER BY createdAtMs DESC")
    fun observeCustomPatterns(): Flow<List<CustomPatternEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPattern(pattern: CustomPatternEntity): Long

    @Query("DELETE FROM custom_patterns WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface ProgressMilestoneDao {
    @Query("SELECT * FROM progress_milestones ORDER BY timestampMs DESC LIMIT :limit")
    fun observeMilestones(limit: Int = 40): Flow<List<ProgressMilestoneEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMilestone(milestone: ProgressMilestoneEntity)

    @Query("DELETE FROM progress_milestones")
    suspend fun clearAll()
}

@Database(
    entities = [
        SessionRecordEntity::class,
        CustomRoutineEntity::class,
        CustomPatternEntity::class,
        ProgressMilestoneEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class VocalCorDatabase : RoomDatabase() {
    abstract fun sessionHistoryDao(): SessionHistoryDao
    abstract fun customRoutineDao(): CustomRoutineDao
    abstract fun customPatternDao(): CustomPatternDao
    abstract fun progressMilestoneDao(): ProgressMilestoneDao

    companion object {
        @Volatile
        private var INSTANCE: VocalCorDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS custom_patterns (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        name TEXT NOT NULL,
                        scalePatternLabel TEXT NOT NULL,
                        eventsEncoded TEXT NOT NULL,
                        defaultBpm INTEGER NOT NULL,
                        styleName TEXT NOT NULL,
                        descendFirst INTEGER NOT NULL,
                        createdAtMs INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS progress_milestones (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        timestampMs INTEGER NOT NULL,
                        kind TEXT NOT NULL,
                        title TEXT NOT NULL,
                        metricValue INTEGER NOT NULL,
                        detailText TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): VocalCorDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VocalCorDatabase::class.java,
                    "vocalcor_local.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

class VocalCorLocalRepository(private val db: VocalCorDatabase) {
    private val sessionDao = db.sessionHistoryDao()
    private val routineDao = db.customRoutineDao()
    private val patternDao = db.customPatternDao()
    private val milestoneDao = db.progressMilestoneDao()

    val recentSessions: Flow<List<SessionRecordEntity>> = sessionDao.observeRecentSessions(30)

    val recentMilestones: Flow<List<ProgressMilestoneEntity>> = milestoneDao.observeMilestones(40)

    val customRoutines: Flow<List<VocalRoutine>> = routineDao.observeCustomRoutines().map { entities ->
        entities.map { entity -> entity.toDomain() }
    }

    val customPatterns: Flow<List<VocalExercise>> = patternDao.observeCustomPatterns().map { entities ->
        val baseCount = ChoralCatalog.exercises.size
        entities.mapIndexed { idx, entity -> entity.toDomain(baseCount + idx) }
    }

    suspend fun recordSession(record: SessionRecordEntity) {
        sessionDao.insertSession(record)
    }

    suspend fun recordMilestone(
        kind: String,
        title: String,
        metricValue: Int,
        detailText: String
    ) {
        milestoneDao.insertMilestone(
            ProgressMilestoneEntity(
                timestampMs = System.currentTimeMillis(),
                kind = kind,
                title = title,
                metricValue = metricValue,
                detailText = detailText
            )
        )
    }

    suspend fun clearHistory() {
        sessionDao.clearAll()
        milestoneDao.clearAll()
    }

    suspend fun saveCustomRoutine(
        name: String,
        description: String,
        steps: List<RoutineStep>,
        accentArgb: Long = 0xFF7C3AEDL
    ) {
        val encoded = steps.joinToString(";") { st ->
            val safeLabel = st.label.replace("|", " ").replace(";", " ")
            val durStr = st.durationSecOverride?.toString() ?: ""
            val patStr = st.customExerciseId?.replace("|", "")?.replace(";", "") ?: ""
            "${st.exerciseIndex}|${st.bpm}|${st.steps}|${st.mode.key}|$safeLabel|$durStr|$patStr"
        }
        routineDao.insertRoutine(
            CustomRoutineEntity(
                name = name.trim(),
                description = description.trim().ifEmpty { "Rutina personalizada (${steps.size} fases)" },
                accentArgb = accentArgb,
                stepsEncoded = encoded
            )
        )
    }

    suspend fun deleteCustomRoutine(routineId: String) {
        val rawId = routineId.removePrefix("custom_").toLongOrNull() ?: return
        routineDao.deleteById(rawId)
    }

    suspend fun saveCustomPattern(
        name: String,
        events: List<ExerciseEvent>,
        defaultBpm: Int,
        style: ExerciseStyle,
        isGlide: Boolean = false
    ): Long {
        val encoded = events.joinToString(",") { ev ->
            val offset = ev.notes.firstOrNull() ?: 0
            val syl = ev.syllable.replace("|", "").replace(",", "").replace(";", "").ifBlank { "ma" }
            val glideFlag = if (isGlide) "1" else "0"
            val staccFlag = if (ev.staccatoSecFactor != null) "1" else "0"
            "$offset|$syl|${ev.beats}|$glideFlag|$staccFlag"
        }
        val degreeLabel = events.joinToString("-") { ev ->
            ev.scaleDegree.ifBlank { (ev.notes.firstOrNull() ?: 0).toString() }
        }.take(28)
        val firstOff = events.firstOrNull()?.notes?.firstOrNull() ?: 0
        val secondOff = events.getOrNull(1)?.notes?.firstOrNull() ?: firstOff
        return patternDao.insertPattern(
            CustomPatternEntity(
                name = name.trim().take(36),
                scalePatternLabel = degreeLabel,
                eventsEncoded = encoded,
                defaultBpm = defaultBpm.coerceIn(56, 152),
                styleName = style.name,
                descendFirst = secondOff < firstOff
            )
        )
    }

    suspend fun deleteCustomPattern(patternId: String) {
        val rawId = patternId.removePrefix("custom_pat_").toLongOrNull() ?: return
        patternDao.deleteById(rawId)
    }

    private fun CustomRoutineEntity.toDomain(): VocalRoutine {
        val parsedSteps = stepsEncoded.split(";").mapNotNull { chunk ->
            val parts = chunk.split("|")
            if (parts.size < 5) return@mapNotNull null
            val exIdx = parts[0].toIntOrNull()?.coerceIn(0, ChoralCatalog.exercises.lastIndex) ?: 0
            val bpm = parts[1].toIntOrNull()?.coerceIn(56, 152) ?: 92
            val stepsCount = parts[2].toIntOrNull()?.coerceIn(1, 16) ?: 6
            val dir = SweepDirection.fromKey(parts[3])
            val label = parts[4].ifBlank { ChoralCatalog.exercises[exIdx].name }
            val durOverride = parts.getOrNull(5)?.toIntOrNull()?.takeIf { it in 10..300 }
            val customExId = parts.getOrNull(6)?.takeIf { it.isNotBlank() }
            RoutineStep(exIdx, bpm, stepsCount, dir, label, durOverride, customExId)
        }.ifEmpty {
            listOf(RoutineStep(0, 90, 6, SweepDirection.UP_DOWN, ChoralCatalog.exercises.first().name))
        }

        return VocalRoutine(
            id = "custom_$id",
            name = name,
            accentColor = Color(accentArgb),
            description = description,
            tags = listOf("Personalizada", "${parsedSteps.size} fases"),
            steps = parsedSteps
        )
    }

    private fun CustomPatternEntity.toDomain(assignedIndex: Int): VocalExercise {
        val style = ExerciseStyle.entries.firstOrNull { it.name == styleName } ?: ExerciseStyle.LEGATO
        val parsedEvents = eventsEncoded.split(",").mapNotNull { chunk ->
            val p = chunk.split("|")
            if (p.size < 3) return@mapNotNull null
            val offset = (p[0].toIntOrNull() ?: 0).coerceIn(-12, 17)
            val syl = p[1].ifBlank { "ma" }
            val beats = (p[2].toFloatOrNull() ?: 1f).coerceIn(0.5f, 4f)
            val glide = p.getOrNull(3) == "1"
            val stacc = p.getOrNull(4) == "1" || style == ExerciseStyle.STACCATO
            val vowel = syl.lastOrNull()?.lowercaseChar()?.let { ch ->
                if (ch in listOf('a', 'e', 'i', 'o', 'u', 'm', 'v', 'z')) ch.toString() else "a"
            } ?: "a"
            ExerciseEvent(
                notes = listOf(offset),
                beats = beats,
                staccatoSecFactor = if (stacc) 0.48f else null,
                syllable = syl,
                vowel = vowel,
                ipaEs = "[$syl]",
                modVowel = if (vowel == "a") "o" else vowel,
                scaleDegree = degreeLabelForOffset(offset),
                isContinuousGlide = glide
            )
        }.ifEmpty {
            listOf(
                ExerciseEvent(listOf(0), 1f, syllable = "ma", vowel = "a", scaleDegree = "1"),
                ExerciseEvent(listOf(4), 1f, syllable = "ma", vowel = "a", scaleDegree = "3"),
                ExerciseEvent(listOf(7), 1f, syllable = "ma", vowel = "a", scaleDegree = "5"),
                ExerciseEvent(listOf(4), 1f, syllable = "ma", vowel = "a", scaleDegree = "3"),
                ExerciseEvent(listOf(0), 2f, syllable = "ma", vowel = "a", scaleDegree = "1")
            )
        }
        val span = (parsedEvents.maxOfOrNull { it.notes.maxOrNull() ?: 0 } ?: 0) -
            (parsedEvents.minOfOrNull { it.notes.minOrNull() ?: 0 } ?: 0)
        return VocalExercise(
            index = assignedIndex,
            id = "custom_pat_$id",
            name = name,
            phase = if (span >= 9) WarmupPhase.EXTENSION else WarmupPhase.RESONANCE,
            category = if (style == ExerciseStyle.STACCATO) ExerciseCategory.AGILITY else ExerciseCategory.RESONANCE,
            style = style,
            goal = "Patrón melódico personalizado ($scalePatternLabel) diseñado para tu coro o estudio diario.",
            how = "Sigue la sílaba y el contorno paso a paso cuidando aire fluido y afinación estable.",
            avoid = "No fuerces los extremos de rango ni pierdas el pulso entre notas.",
            dirGoal = "Trabajar el patrón propio $name adaptado a las necesidades de la obra.",
            dirHow = "Guiar cada cambio de altura con respiración conjunta previa.",
            dirAvoid = "Gesto claro siguiendo el contorno $scalePatternLabel.",
            dirWatchOut = "Evitar tensión mandibular o empujar volumen en el punto más agudo.",
            events = parsedEvents,
            tailBeats = 2f,
            scalePatternLabel = scalePatternLabel.ifBlank { "Patrón propio" },
            defaultBpm = defaultBpm,
            descendFirst = descendFirst,
            dynamicMarking = "mf suave",
            evidenceLevel = EvidenceLevel.D,
            isExtensionPhase = span >= 10
        )
    }

    private fun degreeLabelForOffset(semitones: Int): String = when (semitones) {
        0 -> "1"
        1 -> "♭2"
        2 -> "2"
        3 -> "♭3"
        4 -> "3"
        5 -> "4"
        6 -> "♯4"
        7 -> "5"
        8 -> "♭6"
        9 -> "6"
        10 -> "♭7"
        11 -> "7"
        12 -> "8"
        14 -> "9"
        16 -> "10"
        -1 -> "-7"
        -3 -> "-6"
        -5 -> "-5"
        else -> "${semitones}st"
    }
}
