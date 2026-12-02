package br.com.malhou.data

import br.com.malhou.domain.ContentSet
import br.com.malhou.domain.Exercise
import br.com.malhou.domain.Machine
import br.com.malhou.rules.Availability

class Catalog(val content: ContentSet) {
    val patternsById = content.patterns.associateBy { it.id }
    val exercisesById = content.exercises.associateBy { it.id }

    val orderedMachines: List<Machine> =
        content.machines.sortedWith(
            compareBy<Machine> { priorityRank(it.prioridadeSeletor) }.thenBy { it.nome },
        )

    fun availableExercises(owned: Set<String>): List<Exercise> =
        content.exercises
            .filter { Availability.canPerform(it, owned, content.equipmentAliases) }
            .sortedBy { it.nomePt }

    private fun priorityRank(value: String): Int =
        when (value) {
            "P0" -> 0
            "P1" -> 1
            "P2" -> 2
            "P3" -> 3
            else -> 9
        }
}
