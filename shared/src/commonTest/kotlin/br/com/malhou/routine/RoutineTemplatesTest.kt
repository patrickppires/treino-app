package br.com.malhou.routine

import br.com.malhou.domain.TrainingLevel
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RoutineTemplatesTest {
    @Test
    fun thirtyTemplatesOneRoutinePerDay() {
        val all = RoutineTemplates.all()
        assertEquals(30, all.size)
        all.forEach { t ->
            assertEquals(t.daysPerWeek, t.routines.size, t.title)
            t.routines.forEach { r ->
                assertTrue(r.items.size in 4..7, "${t.title} ${r.name}: ${r.items.size}")
                assertEquals(r.items.size, r.items.map { it.exerciseId }.toSet().size, "repetido em ${r.name}")
            }
        }
    }

    @Test
    fun beginnersDoLessThanAdvanced() {
        val beginner = RoutineTemplates.find(TemplateAudience.MALE, TrainingLevel.INICIANTE, 3)
        val advanced = RoutineTemplates.find(TemplateAudience.MALE, TrainingLevel.AVANCADO, 3)

        fun volume(t: WorkoutTemplate) = t.routines.sumOf { r -> r.items.sumOf { it.sets } }
        assertTrue(volume(beginner) < volume(advanced))
        assertTrue(advanced.routines.any { r -> r.items.any { it.linkWithNext } })
        assertTrue(beginner.routines.none { r -> r.items.any { it.linkWithNext } })
    }

    @Test
    fun femaleTemplatesLeanOnLowerBody() {
        val f = RoutineTemplates.find(TemplateAudience.FEMALE, TrainingLevel.INTERMEDIARIO, 4)
        assertTrue(f.routines.count { it.name.startsWith("Inferior") } == 2)
    }
}
