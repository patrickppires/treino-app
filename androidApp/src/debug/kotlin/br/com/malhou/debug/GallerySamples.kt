package br.com.malhou.debug

import br.com.malhou.domain.SetKind
import br.com.malhou.domain.WorkoutExerciseRef
import br.com.malhou.domain.WorkoutSetLog
import br.com.malhou.routine.PreviousSet
import br.com.malhou.routine.RoutineExercise
import br.com.malhou.ui.home.HomeRoutine

/** Sample workout with every set variant, for the gallery and screenshots. */
object GallerySamples {
    val exercises =
        listOf(
            WorkoutExerciseRef("w", "supino", "Supino na máquina (sentado)", 1, 120, null, 3, 10, 45.0),
            WorkoutExerciseRef("w", "puxada", "Puxada alta (pulley frente)", 2, 90, "puxada", 3, 12, 50.0),
            WorkoutExerciseRef("w", "remada", "Remada sentada (pegada neutra)", 3, 60, "puxada", 3, 12, 40.0),
            WorkoutExerciseRef("w", "extensora", "Cadeira extensora", 4, 45, null, 4, 15, 30.0),
        )

    val previous =
        mapOf(
            "puxada" to listOf(PreviousSet(1, 12, 47.5), PreviousSet(2, 12, 47.5), PreviousSet(3, 10, 47.5)),
            "remada" to listOf(PreviousSet(1, 12, 40.0), PreviousSet(2, 12, 40.0), PreviousSet(3, 12, 40.0)),
            "extensora" to listOf(PreviousSet(1, 15, 30.0), PreviousSet(2, 15, 30.0)),
        )

    val routines =
        listOf(
            HomeRoutine("a", "A", "Peito e tríceps", 5),
            HomeRoutine("b", "B", "Costas e bíceps", 6),
            HomeRoutine("c", "C", "Pernas", 7),
        )

    val routineExercises =
        listOf(
            RoutineExercise("b", "puxada", "Puxada alta (pulley frente)", 1, 4, 12, 50.0, 90, null),
            RoutineExercise("b", "remada", "Remada sentada (pegada neutra)", 2, 3, 12, 42.5, 120, "remada"),
            RoutineExercise("b", "rosca", "Rosca direta na polia", 3, 3, 12, 20.0, 120, "remada"),
            RoutineExercise("b", "pulldown", "Pulldown com braço estendido", 4, 3, 15, null, 60, null),
        )

    private fun set(
        ex: String,
        name: String,
        order: Int,
        n: Int,
        reps: Int,
        kg: Double?,
        kind: SetKind = SetKind.WORK,
        sub: Int = 0,
    ) = WorkoutSetLog("$ex$n$sub$kind", "w", ex, name, order, n, reps, kg, 0L, kind, sub)

    val sets =
        listOf(
            set("supino", "Supino", 1, 0, 15, 20.0, SetKind.WARMUP, 1),
            set("supino", "Supino", 1, 1, 10, 45.0),
            set("supino", "Supino", 1, 2, 9, 45.0),
            set("supino", "Supino", 1, 2, 6, 35.0, SetKind.DROP, 1),
            set("supino", "Supino", 1, 2, 5, 25.0, SetKind.DROP, 2),
            set("puxada", "Puxada", 2, 1, 12, 50.0),
            set("remada", "Remada", 3, 1, 12, 40.0),
            set("puxada", "Puxada", 2, 2, 10, 52.5, SetKind.FAILURE),
            set("extensora", "Extensora", 4, 1, 15, 30.0),
            set("extensora", "Extensora", 4, 1, 4, 30.0, SetKind.REST_PAUSE, 1),
        )
}
