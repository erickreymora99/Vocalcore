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
import com.example.model.ChoralCatalog
import com.example.model.RoutineStep
import com.example.model.SweepDirection
import com.example.model.VocalRoutine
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

@Database(
    entities = [SessionRecordEntity::class, CustomRoutineEntity::class],
    version = 1,
    exportSchema = false
)
abstract class VocalCorDatabase : RoomDatabase() {
    abstract fun sessionHistoryDao(): SessionHistoryDao
    abstract fun customRoutineDao(): CustomRoutineDao

    companion object {
        @Volatile
        private var INSTANCE: VocalCorDatabase? = null

        fun getInstance(context: Context): VocalCorDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VocalCorDatabase::class.java,
                    "vocalcor_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

class VocalCorLocalRepository(private val db: VocalCorDatabase) {
    private val sessionDao = db.sessionHistoryDao()
    private val routineDao = db.customRoutineDao()

    val recentSessions: Flow<List<SessionRecordEntity>> = sessionDao.observeRecentSessions(30)

    val customRoutines: Flow<List<VocalRoutine>> = routineDao.observeCustomRoutines().map { entities ->
        entities.map { entity -> entity.toDomain() }
    }

    suspend fun recordSession(record: SessionRecordEntity) {
        sessionDao.insertSession(record)
    }

    suspend fun clearHistory() {
        sessionDao.clearAll()
    }

    suspend fun saveCustomRoutine(
        name: String,
        description: String,
        steps: List<RoutineStep>,
        accentArgb: Long = 0xFF7C3AEDL
    ) {
        val encoded = steps.joinToString(";") { st ->
            val safeLabel = st.label.replace("|", " ").replace(";", " ")
            "${st.exerciseIndex}|${st.bpm}|${st.steps}|${st.mode.key}|$safeLabel"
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

    private fun CustomRoutineEntity.toDomain(): VocalRoutine {
        val parsedSteps = stepsEncoded.split(";").mapNotNull { chunk ->
            val parts = chunk.split("|")
            if (parts.size < 5) return@mapNotNull null
            val exIdx = parts[0].toIntOrNull()?.coerceIn(0, ChoralCatalog.exercises.lastIndex) ?: 0
            val bpm = parts[1].toIntOrNull()?.coerceIn(56, 152) ?: 92
            val stepsCount = parts[2].toIntOrNull()?.coerceIn(2, 16) ?: 6
            val dir = SweepDirection.fromKey(parts[3])
            val label = parts[4].ifBlank { ChoralCatalog.exercises[exIdx].name }
            RoutineStep(exIdx, bpm, stepsCount, dir, label)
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
}
