package br.com.malhou.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profile WHERE id = 1")
    fun observe(): Flow<ProfileEntity?>

    @Query("SELECT * FROM profile WHERE id = 1")
    suspend fun get(): ProfileEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: ProfileEntity)

    @Query("UPDATE profile SET birthDateIso = :iso WHERE id = 1 AND birthDateIso IS NULL")
    suspend fun setBirthDateIfAbsent(iso: String): Int

    @Query("UPDATE profile SET goal = :goal, level = :level WHERE id = 1")
    suspend fun updateGoalLevel(
        goal: String,
        level: String,
    )
}

@Dao
interface GymDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: GymEntity)
}

@Dao
interface MachineChoiceDao {
    @Query("SELECT * FROM machine_choice")
    fun observeAll(): Flow<List<MachineChoiceEntity>>

    @Query("SELECT * FROM machine_choice")
    suspend fun all(): List<MachineChoiceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MachineChoiceEntity)

    @Query("DELETE FROM machine_choice WHERE machineId = :machineId")
    suspend fun delete(machineId: String)
}

@Dao
interface FlagDao {
    @Query("SELECT value FROM app_flag WHERE key = :key")
    fun observe(key: String): Flow<String?>

    @Query("SELECT value FROM app_flag WHERE key = :key")
    suspend fun get(key: String): String?

    @Query("SELECT * FROM app_flag")
    fun observeAll(): Flow<List<AppFlagEntity>>

    @Query("SELECT * FROM app_flag")
    suspend fun all(): List<AppFlagEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: AppFlagEntity)
}

@Dao
interface ScreeningDao {
    @Insert
    suspend fun insert(entity: ScreeningEntity)

    @Query("SELECT * FROM screening ORDER BY createdAtEpochMs DESC LIMIT 1")
    fun observeLatest(): Flow<ScreeningEntity?>

    @Query("SELECT * FROM screening ORDER BY createdAtEpochMs DESC LIMIT 1")
    suspend fun latest(): ScreeningEntity?

    @Query("SELECT birthDateIso FROM screening ORDER BY createdAtEpochMs ASC LIMIT 1")
    suspend fun oldestBirthDate(): String?
}

@Dao
interface WorkoutDao {
    @Insert
    suspend fun insert(entity: WorkoutEntity)

    @Query("SELECT * FROM workout WHERE id = :id")
    suspend fun get(id: String): WorkoutEntity?

    @Query("SELECT * FROM workout WHERE id = :id")
    fun observe(id: String): Flow<WorkoutEntity?>

    @Query("SELECT * FROM workout WHERE status = 'active' ORDER BY startedAtEpochMs DESC LIMIT 1")
    suspend fun active(): WorkoutEntity?

    @Query("UPDATE workout SET status = :status, endedAtEpochMs = :endedAt WHERE id = :id AND status = 'active'")
    suspend fun close(
        id: String,
        status: String,
        endedAt: Long,
    ): Int

    @Query(
        """
        SELECT w.id AS id,
               w.startedAtEpochMs AS startedAtEpochMs,
               w.endedAtEpochMs AS endedAtEpochMs,
               w.status AS status,
               (SELECT COUNT(*) FROM workout_set s WHERE s.workoutId = w.id AND s.setNumber > 0 AND s.subIndex = 0) AS setCount,
               (SELECT COUNT(*) FROM workout_exercise e WHERE e.workoutId = w.id) AS exerciseCount
        FROM workout w
        ORDER BY w.startedAtEpochMs DESC
        """,
    )
    fun observeHistory(): Flow<List<HistoryProjection>>
}

@Dao
interface WorkoutExerciseDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(entity: WorkoutExerciseEntity)

    @Query("SELECT * FROM workout_exercise WHERE workoutId = :workoutId ORDER BY orderIndex")
    fun observe(workoutId: String): Flow<List<WorkoutExerciseEntity>>

    @Query("SELECT * FROM workout_exercise WHERE workoutId = :workoutId AND exerciseId = :exerciseId")
    suspend fun get(
        workoutId: String,
        exerciseId: String,
    ): WorkoutExerciseEntity?

    @Query("SELECT COALESCE(MAX(orderIndex), 0) FROM workout_exercise WHERE workoutId = :workoutId")
    suspend fun maxOrder(workoutId: String): Int

    @Query("SELECT COUNT(*) FROM workout_exercise WHERE workoutId = :workoutId")
    suspend fun count(workoutId: String): Int

    @Query("SELECT * FROM workout_exercise WHERE workoutId = :workoutId ORDER BY orderIndex")
    suspend fun all(workoutId: String): List<WorkoutExerciseEntity>

    @Query(
        "UPDATE workout_exercise SET restSeconds = :seconds WHERE workoutId = :workoutId AND exerciseId = :exerciseId",
    )
    suspend fun setRest(
        workoutId: String,
        exerciseId: String,
        seconds: Int,
    )

    @Query("UPDATE workout_exercise SET groupId = :groupId WHERE workoutId = :workoutId AND exerciseId = :exerciseId")
    suspend fun setGroup(
        workoutId: String,
        exerciseId: String,
        groupId: String?,
    )

    @Query("DELETE FROM workout_exercise WHERE workoutId = :workoutId AND exerciseId = :exerciseId")
    suspend fun delete(
        workoutId: String,
        exerciseId: String,
    )
}

@Dao
interface WorkoutSetDao {
    @Insert
    suspend fun insert(entity: WorkoutSetEntity)

    @Query("SELECT * FROM workout_set WHERE workoutId = :workoutId ORDER BY orderIndex, setNumber, subIndex")
    fun observe(workoutId: String): Flow<List<WorkoutSetEntity>>

    @Query("SELECT * FROM workout_set WHERE workoutId = :workoutId")
    suspend fun all(workoutId: String): List<WorkoutSetEntity>

    @Query("SELECT * FROM workout_set WHERE workoutId = :workoutId AND exerciseId = :exerciseId")
    suspend fun forExercise(
        workoutId: String,
        exerciseId: String,
    ): List<WorkoutSetEntity>

    @Query("DELETE FROM workout_set WHERE workoutId = :workoutId AND id = :setId")
    suspend fun delete(
        workoutId: String,
        setId: String,
    )

    @Query("DELETE FROM workout_set WHERE workoutId = :workoutId AND exerciseId = :exerciseId")
    suspend fun deleteForExercise(
        workoutId: String,
        exerciseId: String,
    )
}
