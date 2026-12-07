package br.com.malhou.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey val id: Int = 1,
    val birthDateIso: String? = null,
    val goal: String = "saude",
    val level: String = "iniciante",
)

@Entity(tableName = "gym")
data class GymEntity(
    @PrimaryKey val id: String,
    val nome: String,
)

@Entity(tableName = "machine_choice")
data class MachineChoiceEntity(
    @PrimaryKey val machineId: String,
    val hasMachine: Boolean,
    val updatedAtEpochMs: Long,
)

@Entity(tableName = "app_flag")
data class AppFlagEntity(
    @PrimaryKey val key: String,
    val value: String,
)

@Entity(tableName = "screening")
data class ScreeningEntity(
    @PrimaryKey val id: String,
    val createdAtEpochMs: Long,
    val birthDateIso: String,
    val ageYears: Int,
    val answersJson: String,
    val anyYes: Boolean,
    val requiresTermo: Boolean,
    val termoAccepted: Boolean,
    val termoVersion: String?,
    val termoText: String?,
    val termoTypedName: String?,
    val validUntilIso: String,
)

@Entity(tableName = "workout")
data class WorkoutEntity(
    @PrimaryKey val id: String,
    val gymId: String,
    val startedAtEpochMs: Long,
    val endedAtEpochMs: Long?,
    val status: String,
)

@Entity(
    tableName = "workout_exercise",
    primaryKeys = ["workoutId", "exerciseId"],
    foreignKeys = [
        ForeignKey(
            entity = WorkoutEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("workoutId")],
)
data class WorkoutExerciseEntity(
    val workoutId: String,
    val exerciseId: String,
    val exerciseName: String,
    val orderIndex: Int,
    @ColumnInfo(defaultValue = "90") val restSeconds: Int = 90,
    @ColumnInfo(defaultValue = "NULL") val groupId: String? = null,
)

@Entity(
    tableName = "workout_set",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutEntity::class,
            parentColumns = ["id"],
            childColumns = ["workoutId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("workoutId")],
)
data class WorkoutSetEntity(
    @PrimaryKey val id: String,
    val workoutId: String,
    val exerciseId: String,
    val exerciseName: String,
    val orderIndex: Int,
    val setNumber: Int,
    val reps: Int,
    val loadKg: Double?,
    val loggedAtEpochMs: Long,
    @ColumnInfo(defaultValue = "work") val kind: String = "work",
    @ColumnInfo(defaultValue = "0") val subIndex: Int = 0,
)

data class HistoryProjection(
    val id: String,
    val startedAtEpochMs: Long,
    val endedAtEpochMs: Long?,
    val status: String,
    val setCount: Int,
    val exerciseCount: Int,
)
