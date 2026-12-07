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

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(entity: GymEntity)

    @Query("SELECT * FROM gym WHERE id = :id")
    fun observe(id: String): Flow<GymEntity?>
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
               (SELECT COUNT(*) FROM workout_exercise e WHERE e.workoutId = w.id) AS exerciseCount,
               (SELECT r.name FROM routine r WHERE r.id = w.routineId) AS routineName
        FROM workout w
        ORDER BY w.startedAtEpochMs DESC
        """,
    )
    fun observeHistory(): Flow<List<HistoryProjection>>

    @Query(
        "SELECT routineId FROM workout WHERE status = 'finished' AND routineId IS NOT NULL " +
            "ORDER BY endedAtEpochMs DESC LIMIT 1",
    )
    fun observeLastFinishedRoutine(): Flow<String?>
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

    /** Sets of [exerciseId] in its latest finished workout other than [excludeWorkoutId]. */
    @Query(
        """
        SELECT s.* FROM workout_set s
        WHERE s.exerciseId = :exerciseId AND s.workoutId = (
            SELECT w.id FROM workout w
            WHERE w.status = 'finished' AND w.id != :excludeWorkoutId
              AND EXISTS (SELECT 1 FROM workout_set x WHERE x.workoutId = w.id AND x.exerciseId = :exerciseId)
            ORDER BY w.startedAtEpochMs DESC LIMIT 1
        )
        ORDER BY s.setNumber, s.subIndex
        """,
    )
    suspend fun lastTime(
        exerciseId: String,
        excludeWorkoutId: String,
    ): List<WorkoutSetEntity>

    @Query("DELETE FROM workout_set WHERE workoutId = :workoutId AND exerciseId = :exerciseId")
    suspend fun deleteForExercise(
        workoutId: String,
        exerciseId: String,
    )
}

@Dao
interface RoutineDao {
    @Query(
        """
        SELECT r.id AS id, r.name AS name, r.position AS position,
               (SELECT COUNT(*) FROM routine_exercise e WHERE e.routineId = r.id) AS exerciseCount
        FROM routine r ORDER BY r.position
        """,
    )
    fun observeSummaries(): Flow<List<RoutineSummary>>

    @Query("SELECT * FROM routine ORDER BY position")
    suspend fun all(): List<RoutineEntity>

    @Query("SELECT * FROM routine WHERE id = :id")
    suspend fun get(id: String): RoutineEntity?

    @Query("SELECT * FROM routine WHERE id = :id")
    fun observe(id: String): Flow<RoutineEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RoutineEntity)

    @Query("UPDATE routine SET position = :position WHERE id = :id")
    suspend fun setPosition(
        id: String,
        position: Int,
    )

    @Query("DELETE FROM routine WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT * FROM routine_exercise WHERE routineId = :routineId ORDER BY orderIndex")
    fun observeExercises(routineId: String): Flow<List<RoutineExerciseEntity>>

    @Query("SELECT * FROM routine_exercise WHERE routineId = :routineId ORDER BY orderIndex")
    suspend fun exercises(routineId: String): List<RoutineExerciseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExercise(entity: RoutineExerciseEntity)

    @Query("DELETE FROM routine_exercise WHERE routineId = :routineId AND exerciseId = :exerciseId")
    suspend fun deleteExercise(
        routineId: String,
        exerciseId: String,
    )
}
