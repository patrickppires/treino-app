package br.com.malhou.routine

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class RoutineTest {
    private val a = Routine("a", "A", 0)
    private val b = Routine("b", "B", 1)
    private val c = Routine("c", "C", 2)

    @Test
    fun rotationStartsAtFirstAndWraps() {
        assertEquals(a, RoutineRotation.next(listOf(c, a, b), null))
        assertEquals(b, RoutineRotation.next(listOf(a, b, c), "a"))
        assertEquals(a, RoutineRotation.next(listOf(a, b, c), "c"))
        assertEquals(a, RoutineRotation.next(listOf(a, b, c), "deleted"))
        assertNull(RoutineRotation.next(emptyList(), "a"))
    }

    @Test
    fun upcomingStartsAtCurrent() {
        assertEquals(listOf(b, c, a), RoutineRotation.upcoming(listOf(a, b, c), b))
    }

    @Test
    fun moveReordersOnlyWhatChanged() {
        assertEquals(mapOf("c" to 1, "b" to 2), RoutineRotation.move(listOf(a, b, c), "c", -1))
        assertEquals(emptyMap(), RoutineRotation.move(listOf(a, b, c), "a", -1))
    }

    @Test
    fun prefillPrefersSameSetFromLastTime() {
        val last = listOf(PreviousSet(1, 12, 40.0), PreviousSet(2, 10, 42.5))
        assertEquals(PreviousSet(2, 10, 42.5), SetPrefill.suggest(2, last, 12, 30.0))
        assertEquals(PreviousSet(3, 10, 42.5), SetPrefill.suggest(3, last, 12, 30.0))
        assertEquals(PreviousSet(1, 8, 20.0), SetPrefill.suggest(1, emptyList(), 8, 20.0))
        assertEquals(
            PreviousSet(2, 9, 50.0),
            SetPrefill.suggest(2, emptyList(), 8, 20.0, doneToday = listOf(PreviousSet(1, 9, 50.0))),
        )
    }

    @Test
    fun dropIsAboutFortyPercentLighter() {
        assertEquals(25.0, SetPrefill.dropLoad(42.5))
        assertNull(SetPrefill.dropLoad(null))
    }
}
