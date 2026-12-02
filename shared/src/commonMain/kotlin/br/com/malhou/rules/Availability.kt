package br.com.malhou.rules

import br.com.malhou.domain.EquipmentAlias
import br.com.malhou.domain.Exercise
import br.com.malhou.domain.ResistanceType

object Availability {
    fun expand(
        owned: Set<String>,
        aliases: List<EquipmentAlias>,
    ): Set<String> {
        val expanded = owned.toMutableSet()
        aliases.forEach { alias ->
            if (alias.id in owned) expanded += alias.aliasOf
            if (alias.aliasOf in owned) expanded += alias.id
        }
        return expanded
    }

    fun canPerform(
        exercise: Exercise,
        expandedOwned: Set<String>,
    ): Boolean {
        if (exercise.equipamentoIds.isEmpty()) {
            return exercise.tipoResistencia == ResistanceType.PESO_CORPORAL
        }
        return exercise.equipamentoIds.all { it in expandedOwned }
    }

    fun canPerform(
        exercise: Exercise,
        owned: Set<String>,
        aliases: List<EquipmentAlias>,
    ): Boolean = canPerform(exercise, expand(owned, aliases))
}
