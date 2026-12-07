package br.com.malhou.workout

import br.com.malhou.domain.SetKind
import br.com.malhou.domain.WorkoutExerciseRef
import br.com.malhou.domain.WorkoutSetLog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SetPlanningTest {
    private fun set(
        number: Int,
        kind: SetKind = SetKind.WORK,
        sub: Int = 0,
    ) = WorkoutSetLog("id$number$sub$kind", "w", "a", "A", 1, number, 10, 20.0, 0L, kind, sub)

    private fun ex(
        id: String,
        order: Int,
        rest: Int = 90,
        group: String? = null,
    ) = WorkoutExerciseRef("w", id, id.uppercase(), order, rest, group)

    @Test
    fun workSetsCountFromOneAndIgnoreWarmups() {
        assertEquals(SetSlot(1, 0), SetPlanning.slotFor(listOf(set(0, SetKind.WARMUP, 1)), SetKind.WORK))
        assertEquals(SetSlot(3, 0), SetPlanning.slotFor(listOf(set(1), set(2)), SetKind.FAILURE))
    }

    @Test
    fun warmupsStackOnZero() {
        assertEquals(SetSlot(0, 1), SetPlanning.slotFor(emptyList(), SetKind.WARMUP))
        assertEquals(SetSlot(0, 2), SetPlanning.slotFor(listOf(set(0, SetKind.WARMUP, 1)), SetKind.WARMUP))
    }

    @Test
    fun dropContinuesTheLastSet() {
        val logged = listOf(set(1), set(2), set(2, SetKind.DROP, 1))
        assertEquals(SetSlot(2, 2), SetPlanning.slotFor(logged, SetKind.DROP))
        assertEquals(SetSlot(2, 2), SetPlanning.slotFor(logged, SetKind.REST_PAUSE))
    }

    @Test
    fun dropNeedsAPreviousSet() {
        assertNull(SetPlanning.slotFor(emptyList(), SetKind.DROP))
        assertNull(SetPlanning.slotFor(listOf(set(0, SetKind.WARMUP, 1)), SetKind.REST_PAUSE))
    }

    @Test
    fun eachExerciseKeepsItsOwnRest() {
        val list = listOf(ex("a", 1, rest = 180), ex("b", 2, rest = 60))
        assertEquals(RestPlan(180, "a"), SetPlanning.restAfter(list, "a", SetKind.WORK))
        assertEquals(RestPlan(60, "b"), SetPlanning.restAfter(list, "b", SetKind.WORK))
    }

    @Test
    fun dropAndRestPauseHaveTheirOwnPause() {
        val list = listOf(ex("a", 1, rest = 120))
        assertEquals(RestPlan(0, "a"), SetPlanning.restAfter(list, "a", SetKind.DROP))
        assertEquals(RestPlan(15, "a"), SetPlanning.restAfter(list, "a", SetKind.REST_PAUSE))
    }

    @Test
    fun bisetGoesStraightToTheNextThenRests() {
        val list = listOf(ex("a", 1, rest = 60, group = "a"), ex("b", 2, rest = 120, group = "a"), ex("c", 3))
        assertEquals(RestPlan(0, "b"), SetPlanning.restAfter(list, "a", SetKind.WORK))
        assertEquals(RestPlan(120, "a"), SetPlanning.restAfter(list, "b", SetKind.WORK))
        assertEquals(RestPlan(0, "a"), SetPlanning.restAfter(list, "a", SetKind.WARMUP))
    }

    @Test
    fun restIsClamped() {
        assertEquals(600, SetPlanning.clampRest(9999))
        assertEquals(0, SetPlanning.clampRest(-5))
    }

    @Test
    fun linkBuildsBisetAndTriset() {
        val list = listOf(ex("a", 1), ex("b", 2), ex("c", 3))
        assertEquals(mapOf("a" to "a", "b" to "a"), SetPlanning.linkWithNext(list, "a"))
        val biset = listOf(ex("a", 1, group = "a"), ex("b", 2, group = "a"), ex("c", 3))
        assertEquals(mapOf("c" to "a"), SetPlanning.linkWithNext(biset, "b"))
        assertEquals(emptyMap(), SetPlanning.linkWithNext(list, "c"))
    }

    @Test
    fun unlinkDissolvesOrRenames() {
        val biset = listOf(ex("a", 1, group = "a"), ex("b", 2, group = "a"))
        assertEquals(mapOf("a" to null, "b" to null), SetPlanning.unlink(biset, "a"))
        val triset = listOf(ex("a", 1, group = "a"), ex("b", 2, group = "a"), ex("c", 3, group = "a"))
        assertEquals(mapOf("a" to null, "b" to "b", "c" to "b"), SetPlanning.unlink(triset, "a"))
        assertEquals(mapOf<String, String?>("c" to null), SetPlanning.unlink(triset, "c"))
    }
}
