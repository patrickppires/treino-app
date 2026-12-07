package br.com.malhou.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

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
    version = 2,
    exportSchema = false,
)
abstract class MalhouDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao

    abstract fun gymDao(): GymDao

    abstract fun machineChoiceDao(): MachineChoiceDao

    abstract fun flagDao(): FlagDao

    abstract fun screeningDao(): ScreeningDao

    abstract fun workoutDao(): WorkoutDao

    abstract fun workoutExerciseDao(): WorkoutExerciseDao

    abstract fun workoutSetDao(): WorkoutSetDao

    companion object {
        fun create(context: Context): MalhouDatabase =
            Room.databaseBuilder(
                context,
                MalhouDatabase::class.java,
                "malhou.db",
            ).addMigrations(MIGRATION_1_2).build()

        /** Descanso por exercício, bi-set e tipo de série (aquecimento, drop, rest-pause…). */
        val MIGRATION_1_2 =
            object : Migration(1, 2) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE workout_exercise ADD COLUMN restSeconds INTEGER NOT NULL DEFAULT 90")
                    db.execSQL("ALTER TABLE workout_exercise ADD COLUMN groupId TEXT DEFAULT NULL")
                    db.execSQL("ALTER TABLE workout_set ADD COLUMN kind TEXT NOT NULL DEFAULT 'work'")
                    db.execSQL("ALTER TABLE workout_set ADD COLUMN subIndex INTEGER NOT NULL DEFAULT 0")
                }
            }
    }
}
