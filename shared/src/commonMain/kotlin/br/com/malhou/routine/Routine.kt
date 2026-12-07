package br.com.malhou.routine

import br.com.malhou.domain.WorkoutExerciseRef

/** A saved workout plan ("ficha"): A, B, C… done in rotation. */
data class Routine(
    val id: String,
    val name: String,
    val position: Int,
)

/** One exercise of a routine, with the targets that prefill the workout. */
data class RoutineExercise(
    val routineId: String,
    val exerciseId: String,
    val exerciseName: String,
    val orderIndex: Int,
    val targetSets: Int = DEFAULT_SETS,
    val targetReps: Int = DEFAULT_REPS,
    val targetLoadKg: Double? = null,
    val restSeconds: Int = WorkoutExerciseRef.DEFAULT_REST_SECONDS,
    val groupId: String? = null,
) {
    /** Same shape as a workout exercise, so bi-set rules work on routines too. */
    fun asWorkoutRef(): WorkoutExerciseRef =
        WorkoutExerciseRef(routineId, exerciseId, exerciseName, orderIndex, restSeconds, groupId)

    companion object {
        const val DEFAULT_SETS = 3
        const val DEFAULT_REPS = 12
        const val MAX_SETS = 10
        const val MAX_REPS = 100
    }
}

object RoutineRotation {
    /**
     * Today's routine: the one after the last routine that was finished, in list order.
     * Wraps around; with no finished routine (or one that was deleted) it starts at the first.
     */
    fun next(
        routines: List<Routine>,
        lastFinishedRoutineId: String?,
    ): Routine? {
        val ordered = routines.sortedBy { it.position }
        if (ordered.isEmpty()) return null
        val index = ordered.indexOfFirst { it.id == lastFinishedRoutineId }
        return if (index < 0) ordered.first() else ordered[(index + 1) % ordered.size]
    }

    /** The routines after [current], in the order they will come. */
    fun upcoming(
        routines: List<Routine>,
        current: Routine?,
    ): List<Routine> {
        val ordered = routines.sortedBy { it.position }
        val index = ordered.indexOfFirst { it.id == current?.id }
        if (index < 0) return ordered
        return ordered.drop(index) + ordered.take(index)
    }

    /** Letter shown for the routine at [position] among [count]: A, B, C… */
    fun letter(index: Int): String = if (index in 0..25) ('A' + index).toString() else (index + 1).toString()

    /** New positions after moving [routineId] by [delta] (−1 up, +1 down). */
    fun move(
        routines: List<Routine>,
        routineId: String,
        delta: Int,
    ): Map<String, Int> {
        val ordered = routines.sortedBy { it.position }.toMutableList()
        val from = ordered.indexOfFirst { it.id == routineId }
        if (from < 0) return emptyMap()
        val to = (from + delta).coerceIn(0, ordered.lastIndex)
        if (to == from) return emptyMap()
        ordered.add(to, ordered.removeAt(from))
        return ordered.mapIndexed {
                i,
                r,
            ->
            r.id to i
        }.filter { (id, pos) -> routines.first { it.id == id }.position != pos }
            .toMap()
    }
}

/** What one exercise looked like in its latest finished workout, to prefill today. */
data class PreviousSet(
    val setNumber: Int,
    val reps: Int,
    val loadKg: Double?,
)

object SetPrefill {
    /**
     * Reps and load suggested for work set [setNumber]:
     * same set from last time, else the last set from last time, else the routine target.
     */
    fun suggest(
        setNumber: Int,
        previous: List<PreviousSet>,
        targetReps: Int?,
        targetLoadKg: Double?,
        doneToday: List<PreviousSet> = emptyList(),
    ): PreviousSet {
        previous.firstOrNull { it.setNumber == setNumber }?.let { return it.copy(setNumber = setNumber) }
        doneToday.maxByOrNull { it.setNumber }?.let { return it.copy(setNumber = setNumber) }
        previous.maxByOrNull { it.setNumber }?.let { return it.copy(setNumber = setNumber) }
        return PreviousSet(setNumber, targetReps ?: RoutineExercise.DEFAULT_REPS, targetLoadKg)
    }

    /** Drop set load: about 40% lighter, rounded to 2.5 kg. */
    fun dropLoad(loadKg: Double?): Double? {
        loadKg ?: return null
        val raw = loadKg * 0.6
        return (kotlin.math.round(raw / 2.5) * 2.5).coerceAtLeast(0.0)
    }
}
