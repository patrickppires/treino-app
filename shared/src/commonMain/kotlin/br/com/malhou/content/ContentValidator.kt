package br.com.malhou.content

import br.com.malhou.domain.ContentSet
import br.com.malhou.domain.ResistanceType
import br.com.malhou.domain.SignatureStatus
import br.com.malhou.domain.SubstituteTier

object ContentValidator {
    private val slug = Regex("^[a-z][a-z0-9_]*$")
    private val machineId = Regex("^[A-Z0-9]+(?:-[A-Z0-9]+)*$")
    private val version = Regex("^[0-9]+\\.[0-9]+\\.[0-9]+$")
    private val priority = Regex("^P[0-3]$")
    private val signedDay = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}")

    fun validate(content: ContentSet): List<String> {
        val errors = mutableListOf<String>()
        if (content.schemaVersion != ContentSets.SUPPORTED_SCHEMA) {
            errors += "schema_version ${content.schemaVersion} não é suportado"
        }
        if (!version.matches(content.contentVersion)) {
            errors += "content_version inválida"
        }
        if (content.signature.isBlank()) {
            errors += "signature vazia"
        }
        if (content.notes.isBlank()) {
            errors += "notes vazio"
        }
        when (content.signatureStatus) {
            SignatureStatus.PLACEHOLDER -> {
                if (content.signedBy != null || content.signedAt != null) {
                    errors += "placeholder não pode ter signed_by ou signed_at"
                }
            }
            SignatureStatus.SIGNED -> {
                if (content.signedBy.isNullOrBlank() || content.signedAt.isNullOrBlank()) {
                    errors += "conteúdo assinado exige signed_by e signed_at"
                } else if (content.signedAt.let { signedDay.containsMatchIn(it).not() }) {
                    errors += "signed_at inválido"
                }
                if (content.signature == "unsigned-placeholder") {
                    errors += "assinatura placeholder não conta como signed"
                }
            }
        }
        if (content.patterns.isEmpty()) errors += "sem padrões"
        if (content.machines.isEmpty()) errors += "sem máquinas"
        if (content.exercises.isEmpty()) errors += "sem exercícios"

        val patternIds = content.patterns.map { it.id }
        errors += duplicates("padrão", patternIds)
        val patternSet = patternIds.toSet()
        content.patterns.forEach { pattern ->
            if (pattern.id.isBlank() || pattern.nome.isBlank()) {
                errors += "padrão com id ou nome vazio"
            }
        }

        val machineIds = content.machines.map { it.id }
        errors += duplicates("máquina", machineIds)
        val machineSet = machineIds.toSet()
        content.machines.forEach { machine ->
            if (!machineId.matches(machine.id)) errors += "id de máquina inválido: ${machine.id}"
            if (machine.nome.isBlank() || machine.grupoSeletor.isBlank()) {
                errors += "${machine.id}: nome ou grupo vazio"
            }
            if (!priority.matches(machine.prioridadeSeletor)) {
                errors += "${machine.id}: prioridade inválida"
            }
            if (machine.padraoIds.isEmpty()) errors += "${machine.id}: sem padrões"
            machine.padraoIds.forEach { patternId ->
                if (patternId !in patternSet) errors += "${machine.id}: padrão desconhecido $patternId"
            }
        }

        content.equipmentAliases.forEach { alias ->
            if (alias.id == alias.aliasOf) errors += "alias de si mesmo: ${alias.id}"
            if (alias.id !in machineSet || alias.aliasOf !in machineSet) {
                errors += "alias aponta para máquina inexistente: ${alias.id} -> ${alias.aliasOf}"
            }
            if (alias.note.isBlank()) errors += "alias sem nota: ${alias.id}"
        }

        val exerciseIds = content.exercises.map { it.id }
        errors += duplicates("exercício", exerciseIds)
        val exerciseSet = exerciseIds.toSet()
        content.exercises.forEach { exercise ->
            if (!slug.matches(exercise.id)) errors += "slug inválido: ${exercise.id}"
            if (exercise.nomePt.isBlank() || exercise.motivoFlag.isBlank() || exercise.resumoExecucao.isBlank()) {
                errors += "${exercise.id}: texto obrigatório vazio"
            }
            if (exercise.fonte.isEmpty()) errors += "${exercise.id}: fonte vazia"
            if (!slug.matches(exercise.familiaId)) errors += "${exercise.id}: familia_id inválido"
            if (exercise.padraoId !in patternSet) errors += "${exercise.id}: padrão desconhecido"
            if (exercise.musculosPrimarios.isEmpty()) errors += "${exercise.id}: sem músculo primário"
            val overlap = exercise.musculosPrimarios.toSet().intersect(exercise.musculosSecundarios.toSet())
            if (overlap.isNotEmpty()) errors += "${exercise.id}: músculo repetido entre primário e secundário"
            (exercise.musculosPrimarios + exercise.musculosSecundarios).forEach { muscle ->
                if (!slug.matches(muscle)) errors += "${exercise.id}: músculo inválido $muscle"
            }
            exercise.equipamentoIds.forEach { equipmentId ->
                if (equipmentId !in machineSet) errors += "${exercise.id}: equipamento desconhecido $equipmentId"
            }
            if (exercise.equipamentoIds.size != exercise.equipamentoIds.toSet().size) {
                errors += "${exercise.id}: equipamento repetido"
            }
            if (exercise.equipamentoIds.isEmpty() && exercise.tipoResistencia != ResistanceType.PESO_CORPORAL) {
                errors += "${exercise.id}: sem equipamento só é válido com peso corporal"
            }
            if (exercise.precisaRt && exercise.observacaoRt.isNullOrBlank()) {
                errors += "${exercise.id}: precisa_rt sem observação"
            }
        }

        val pairs = content.substitutes.map { it.exerciseId to it.substituteId }
        errors += duplicates("substituto", pairs.map { "${it.first}->${it.second}" })
        content.substitutes.forEach { link ->
            if (link.exerciseId == link.substituteId) {
                errors += "substituto de si mesmo: ${link.exerciseId}"
            }
            if (link.exerciseId !in exerciseSet || link.substituteId !in exerciseSet) {
                errors += "substituto com id desconhecido: ${link.exerciseId} -> ${link.substituteId}"
            }
            if (link.score.isNaN() || link.score < 0.0 || link.score > 1.0) {
                errors += "score fora de 0..1: ${link.exerciseId}"
            } else if (tierFor(link.score) != link.tier) {
                errors += "tier não bate com o score: ${link.exerciseId} -> ${link.substituteId}"
            }
            if (link.motivo.isBlank()) errors += "substituto sem motivo: ${link.exerciseId}"
        }
        return errors
    }

    private fun tierFor(score: Double): SubstituteTier? =
        when {
            score >= 0.80 -> SubstituteTier.A
            score >= 0.60 -> SubstituteTier.B
            score >= 0.40 -> SubstituteTier.C
            else -> null
        }

    private fun duplicates(
        label: String,
        ids: List<String>,
    ): List<String> {
        val seen = mutableSetOf<String>()
        val dupes = linkedSetOf<String>()
        ids.forEach { id ->
            if (!seen.add(id)) dupes += id
        }
        return dupes.map { "$label duplicado: $it" }
    }
}
