package br.com.malhou.rules

import br.com.malhou.domain.Goal

data class SessionSlot(
    val id: String,
    val titlePt: String,
    val patternIds: List<String>,
    val preferCompound: Boolean,
    val required: Boolean = true,
)

object SessionTemplates {
    fun forGoal(goal: Goal): List<SessionSlot> =
        when (goal) {
            Goal.HIPERTROFIA ->
                listOf(
                    slot("agachar", "Agachar", listOf("JOELHO_AGACHAR"), preferCompound = true),
                    slot("empurrar_pernas", "Empurrar pernas", listOf("JOELHO_EMPURRAR"), preferCompound = true),
                    slot("joelho_ext", "Extensão de joelho", listOf("EXT_JOELHO"), preferCompound = false),
                    slot(
                        "posterior",
                        "Posterior e quadril",
                        listOf("QUADRIL_EXT", "FLEX_JOELHO"),
                        preferCompound = true,
                    ),
                    slot("empurrar_h", "Empurrar horizontal", listOf("EMP_H"), preferCompound = true),
                    slot("puxar", "Puxar", listOf("PUX_V", "PUX_H"), preferCompound = true),
                    slot("empurrar_v", "Empurrar vertical", listOf("EMP_V"), preferCompound = true),
                    slot("bracos", "Braços", listOf("FLEX_COTOVELO", "EXT_COTOVELO"), preferCompound = false),
                    slot("core", "Core", listOf("CORE_ANTI", "CORE_FLEX"), preferCompound = false),
                    slot("panturrilha", "Panturrilha", listOf("FLEX_PLANTAR"), preferCompound = false),
                )
            Goal.FORCA ->
                listOf(
                    slot("agachar", "Agachar", listOf("JOELHO_AGACHAR"), preferCompound = true),
                    slot("posterior", "Dobradiça de quadril", listOf("QUADRIL_EXT"), preferCompound = true),
                    slot("empurrar_h", "Empurrar horizontal", listOf("EMP_H"), preferCompound = true),
                    slot("puxar", "Puxar", listOf("PUX_V", "PUX_H"), preferCompound = true),
                    slot("empurrar_v", "Empurrar vertical", listOf("EMP_V"), preferCompound = true),
                    slot("core", "Core", listOf("CORE_ANTI", "CORE_EXT"), preferCompound = false),
                )
            Goal.EMAGRECIMENTO ->
                listOf(
                    slot("loco", "Locomoção", listOf("LOCOMOCAO"), preferCompound = false, required = false),
                    slot("agachar", "Agachar", listOf("JOELHO_AGACHAR", "JOELHO_EMPURRAR"), preferCompound = true),
                    slot("empurrar_h", "Empurrar horizontal", listOf("EMP_H"), preferCompound = true),
                    slot("puxar", "Puxar", listOf("PUX_H", "PUX_V"), preferCompound = true),
                    slot(
                        "posterior",
                        "Posterior e quadril",
                        listOf("QUADRIL_EXT", "FLEX_JOELHO"),
                        preferCompound = true,
                    ),
                    slot("core", "Core", listOf("CORE_ANTI", "CORE_FLEX"), preferCompound = false),
                )
            Goal.SAUDE ->
                listOf(
                    slot(
                        "empurrar_pernas",
                        "Empurrar pernas",
                        listOf("JOELHO_EMPURRAR", "JOELHO_AGACHAR"),
                        preferCompound = true,
                    ),
                    slot("empurrar_h", "Empurrar horizontal", listOf("EMP_H"), preferCompound = true),
                    slot("puxar", "Puxar", listOf("PUX_V", "PUX_H"), preferCompound = true),
                    slot(
                        "posterior",
                        "Posterior e quadril",
                        listOf("FLEX_JOELHO", "QUADRIL_EXT"),
                        preferCompound = false,
                    ),
                    slot("core", "Core", listOf("CORE_ANTI", "CORE_FLEX"), preferCompound = false),
                    slot("loco", "Locomoção", listOf("LOCOMOCAO"), preferCompound = false, required = false),
                )
        }

    private fun slot(
        id: String,
        title: String,
        patterns: List<String>,
        preferCompound: Boolean,
        required: Boolean = true,
    ): SessionSlot =
        SessionSlot(
            id = id,
            titlePt = title,
            patternIds = patterns,
            preferCompound = preferCompound,
            required = required,
        )
}
