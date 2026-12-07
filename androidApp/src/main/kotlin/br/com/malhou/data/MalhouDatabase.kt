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
        RoutineEntity::class,
        RoutineExerciseEntity::class,
    ],
    version = 3,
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

    abstract fun routineDao(): RoutineDao

    companion object {
        fun create(context: Context): MalhouDatabase =
            Room.databaseBuilder(
                context,
                MalhouDatabase::class.java,
                "malhou.db",
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build()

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

        /** Fichas (rotinas) em rodízio e metas de séries no treino. */
        val MIGRATION_2_3 =
            object : Migration(2, 3) {
                override fun migrate(db: SupportSQLiteDatabase) {
                    db.execSQL("ALTER TABLE workout ADD COLUMN routineId TEXT DEFAULT NULL")
                    db.execSQL("ALTER TABLE workout_exercise ADD COLUMN targetSets INTEGER NOT NULL DEFAULT 0")
                    db.execSQL("ALTER TABLE workout_exercise ADD COLUMN targetReps INTEGER DEFAULT NULL")
                    db.execSQL("ALTER TABLE workout_exercise ADD COLUMN targetLoadKg REAL DEFAULT NULL")
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS routine (id TEXT NOT NULL, name TEXT NOT NULL, " +
                            "position INTEGER NOT NULL, PRIMARY KEY(id))",
                    )
                    db.execSQL(
                        "CREATE TABLE IF NOT EXISTS routine_exercise (routineId TEXT NOT NULL, " +
                            "exerciseId TEXT NOT NULL, exerciseName TEXT NOT NULL, orderIndex INTEGER NOT NULL, " +
                            "targetSets INTEGER NOT NULL, targetReps INTEGER NOT NULL, targetLoadKg REAL, " +
                            "restSeconds INTEGER NOT NULL, groupId TEXT, PRIMARY KEY(routineId, exerciseId), " +
                            "FOREIGN KEY(routineId) REFERENCES routine(id) ON UPDATE NO ACTION ON DELETE CASCADE)",
                    )
                    db.execSQL(
                        "CREATE INDEX IF NOT EXISTS index_routine_exercise_routineId ON routine_exercise(routineId)",
                    )
                }
            }
    }
}
