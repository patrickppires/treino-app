package br.com.malhou.workout

import br.com.malhou.domain.SetKind
import br.com.malhou.domain.WorkoutExerciseRef
import br.com.malhou.domain.WorkoutSetLog

/** Where a new set lands: its number and its position inside that number. */
data class SetSlot(val setNumber: Int, val subIndex: Int)

/** What happens after a set is saved: how long to rest and which exercise comes next. */
data class RestPlan(val seconds: Int, val nextExerciseId: String)

object SetPlanning {
    const val MIN_REST_SECONDS = 0
    const val MAX_REST_SECONDS = 600
    const val REST_STEP_SECONDS = 15
    const val REST_PAUSE_SECONDS = 15

    fun clampRest(seconds: Int): Int = seconds.coerceIn(MIN_REST_SECONDS, MAX_REST_SECONDS)

    /**
     * Number for a new set of one exercise, given the sets already logged for it.
     * Returns null for a drop or rest-pause with no previous set to continue.
     */
    fun slotFor(
        logged: List<WorkoutSetLog>,
        kind: SetKind,
    ): SetSlot? {
        val counted = logged.filter { it.kind != SetKind.WARMUP }
        return when {
            kind == SetKind.WARMUP ->
                SetSlot(0, (logged.filter { it.kind == SetKind.WARMUP }.maxOfOrNull { it.subIndex } ?: 0) + 1)
            kind.continuesPrevious -> {
                val last = counted.maxOfOrNull { it.setNumber } ?: return null
                val sub = counted.filter { it.setNumber == last }.maxOf { it.subIndex }
                SetSlot(last, sub + 1)
            }
            else -> SetSlot((counted.maxOfOrNull { it.setNumber } ?: 0) + 1, 0)
        }
    }

    /** Exercises that share the group of [exerciseId], in workout order (just itself when ungrouped). */
    fun groupOf(
        exercises: List<WorkoutExerciseRef>,
        exerciseId: String,
    ): List<WorkoutExerciseRef> {
        val self = exercises.firstOrNull { it.exerciseId == exerciseId } ?: return emptyList()
        val group = self.groupId ?: return listOf(self)
        return exercises.filter { it.groupId == group }.sortedBy { it.orderIndex }
    }

    /**
     * Rest after a set of [exerciseId] of [kind].
     * - drop: no rest, same exercise;
     * - rest-pause: a short pause, same exercise;
     * - inside a bi-set/tri-set: no rest until the last exercise of the round,
     *   then the longest rest of the group, back to the first one.
     */
    fun restAfter(
        exercises: List<WorkoutExerciseRef>,
        exerciseId: String,
        kind: SetKind,
    ): RestPlan {
        if (kind == SetKind.DROP) return RestPlan(0, exerciseId)
        if (kind == SetKind.REST_PAUSE) return RestPlan(REST_PAUSE_SECONDS, exerciseId)
        val group = groupOf(exercises, exerciseId)
        if (group.size <= 1) {
            val rest = group.firstOrNull()?.restSeconds ?: WorkoutExerciseRef.DEFAULT_REST_SECONDS
            return RestPlan(clampRest(rest), exerciseId)
        }
        // Aquecimento não gira o bi-set.
        if (kind == SetKind.WARMUP) return RestPlan(0, exerciseId)
        val index = group.indexOfFirst { it.exerciseId == exerciseId }
        return if (index < group.lastIndex) {
            RestPlan(0, group[index + 1].exerciseId)
        } else {
            RestPlan(clampRest(group.maxOf { it.restSeconds }), group.first().exerciseId)
        }
    }

    /**
     * Joins [exerciseId] with the exercise right after it in workout order.
     * Returns the new groupId for every exercise whose group changes.
     */
    fun linkWithNext(
        exercises: List<WorkoutExerciseRef>,
        exerciseId: String,
    ): Map<String, String?> {
        val ordered = exercises.sortedBy { it.orderIndex }
        val index = ordered.indexOfFirst { it.exerciseId == exerciseId }
        if (index < 0 || index == ordered.lastIndex) return emptyMap()
        val self = ordered[index]
        val next = ordered[index + 1]
        val target = self.groupId ?: next.groupId ?: self.exerciseId
        val members =
            ordered.filter {
                it.exerciseId == self.exerciseId ||
                    it.exerciseId == next.exerciseId ||
                    (self.groupId != null && it.groupId == self.groupId) ||
                    (next.groupId != null && it.groupId == next.groupId)
            }
        return members.filter { it.groupId != target }.associate { it.exerciseId to target }
    }

    /** Takes [exerciseId] out of its group; a group left with one exercise is dissolved. */
    fun unlink(
        exercises: List<WorkoutExerciseRef>,
        exerciseId: String,
    ): Map<String, String?> {
        val self = exercises.firstOrNull { it.exerciseId == exerciseId } ?: return emptyMap()
        val group = self.groupId ?: return emptyMap()
        val rest = exercises.filter { it.groupId == group && it.exerciseId != exerciseId }
        val changes = mutableMapOf<String, String?>(exerciseId to null)
        if (rest.size == 1) {
            changes[rest.single().exerciseId] = null
        } else if (group == exerciseId) {
            // O id do grupo era este exercício: renomeia para o primeiro que fica.
            val newId = rest.minBy { it.orderIndex }.exerciseId
            rest.forEach { changes[it.exerciseId] = newId }
        }
        return changes
    }
}
