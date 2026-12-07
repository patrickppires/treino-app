package br.com.malhou.workout

import br.com.malhou.domain.WorkoutStatus

enum class WorkoutEvent {
    FINISH,
    STOP_SYMPTOMS,
}

enum class SetProblem {
    REPS,
    LOAD,
    CLOSED,

    // Drop ou rest-pause sem uma série antes para continuar.
    NO_PREVIOUS_SET,
}

sealed class SetCheck {
    data object Valid : SetCheck()

    data class Invalid(val problem: SetProblem) : SetCheck()
}

object WorkoutRules {
    const val MIN_REPS: Int = 1
    const val MAX_REPS: Int = 999
    const val MAX_LOAD_KG: Double = 2000.0

    fun checkSet(
        reps: Int,
        loadKg: Double?,
    ): SetCheck {
        if (reps !in MIN_REPS..MAX_REPS) return SetCheck.Invalid(SetProblem.REPS)
        if (loadKg != null && (loadKg.isNaN() || loadKg.isInfinite() || loadKg < 0.0 || loadKg > MAX_LOAD_KG)) {
            return SetCheck.Invalid(SetProblem.LOAD)
        }
        return SetCheck.Valid
    }

    fun canMutate(status: WorkoutStatus): Boolean = status == WorkoutStatus.ACTIVE

    fun transition(
        status: WorkoutStatus,
        event: WorkoutEvent,
    ): WorkoutStatus? {
        if (status != WorkoutStatus.ACTIVE) return null
        return when (event) {
            WorkoutEvent.FINISH -> WorkoutStatus.FINISHED
            WorkoutEvent.STOP_SYMPTOMS -> WorkoutStatus.STOPPED_SYMPTOMS
        }
    }
}
