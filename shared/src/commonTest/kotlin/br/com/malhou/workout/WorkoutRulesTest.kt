package br.com.malhou.workout

import br.com.malhou.domain.WorkoutStatus
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WorkoutRulesTest {
    @Test
    fun repsAndLoadBounds() {
        assertIs<SetCheck.Valid>(WorkoutRules.checkSet(10, 20.0))
        assertIs<SetCheck.Valid>(WorkoutRules.checkSet(8, null))
        assertEquals(SetProblem.REPS, (WorkoutRules.checkSet(0, 10.0) as SetCheck.Invalid).problem)
        assertEquals(SetProblem.LOAD, (WorkoutRules.checkSet(8, -1.0) as SetCheck.Invalid).problem)
        assertEquals(SetProblem.LOAD, (WorkoutRules.checkSet(8, Double.NaN) as SetCheck.Invalid).problem)
    }

    @Test
    fun symptomsStopClosesTheWorkout() {
        assertEquals(
            WorkoutStatus.STOPPED_SYMPTOMS,
            WorkoutRules.transition(WorkoutStatus.ACTIVE, WorkoutEvent.STOP_SYMPTOMS),
        )
        assertNull(WorkoutRules.transition(WorkoutStatus.STOPPED_SYMPTOMS, WorkoutEvent.FINISH))
        assertTrue(WorkoutRules.canMutate(WorkoutStatus.ACTIVE))
        assertTrue(!WorkoutRules.canMutate(WorkoutStatus.STOPPED_SYMPTOMS))
    }

    @Test
    fun finishOnlyFromActive() {
        assertEquals(WorkoutStatus.FINISHED, WorkoutRules.transition(WorkoutStatus.ACTIVE, WorkoutEvent.FINISH))
        assertNull(WorkoutRules.transition(WorkoutStatus.FINISHED, WorkoutEvent.FINISH))
    }
}
