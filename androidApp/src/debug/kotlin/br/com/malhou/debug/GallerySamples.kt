package br.com.malhou.debug

import br.com.malhou.domain.SetKind
import br.com.malhou.domain.WorkoutExerciseRef
import br.com.malhou.domain.WorkoutSetLog

/** Sample workout with every set variant, for the gallery and screenshots. */
object GallerySamples {
    val exercises =
        listOf(
            WorkoutExerciseRef("w", "supino", "Supino na máquina (sentado)", 1, restSeconds = 120),
            WorkoutExerciseRef("w", "puxada", "Puxada alta (pulley frente)", 2, restSeconds = 90, groupId = "puxada"),
            WorkoutExerciseRef("w", "remada", "Remada sentada na máquina com pegada neutra", 3, 60, "puxada"),
            WorkoutExerciseRef("w", "extensora", "Cadeira extensora", 4, restSeconds = 45),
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
