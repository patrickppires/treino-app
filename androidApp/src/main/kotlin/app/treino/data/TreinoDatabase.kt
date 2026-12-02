package app.treino.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProfileEntity::class,
        GymEntity::class,
        MachineChoiceEntity::class,
        AppFlagEntity::class,
        ScreeningEntity::class,
        WorkoutEntity::class,
        WorkoutExerciseEntity::class,
        WorkoutSetEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class TreinoDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao

    abstract fun gymDao(): GymDao

    abstract fun machineChoiceDao(): MachineChoiceDao

    abstract fun flagDao(): FlagDao

    abstract fun screeningDao(): ScreeningDao

    abstract fun workoutDao(): WorkoutDao

    abstract fun workoutExerciseDao(): WorkoutExerciseDao

    abstract fun workoutSetDao(): WorkoutSetDao

    companion object {
        fun create(context: Context): TreinoDatabase =
            Room.databaseBuilder(
                context,
                TreinoDatabase::class.java,
                "treino.db",
            ).build()
    }
}
