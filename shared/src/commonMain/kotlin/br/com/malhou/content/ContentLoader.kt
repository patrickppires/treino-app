package br.com.malhou.content

import br.com.malhou.domain.ConservativeFlag
import br.com.malhou.domain.ContentSet
import br.com.malhou.domain.EquipmentAlias
import br.com.malhou.domain.Exercise
import br.com.malhou.domain.ExerciseRole
import br.com.malhou.domain.ExerciseSubstitute
import br.com.malhou.domain.Machine
import br.com.malhou.domain.MovementPattern
import br.com.malhou.domain.ResistanceType
import br.com.malhou.domain.RtReviewStatus
import br.com.malhou.domain.SignatureStatus
import br.com.malhou.domain.SubstituteTier
import br.com.malhou.domain.TorqueProfile
import br.com.malhou.domain.TrainingLevel
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

object ContentSets {
    const val BUNDLED_PATH: String = "content_sets/0.1.0.json"
    const val SUPPORTED_SCHEMA: Int = 1
}

sealed class ContentLoad {
    data class Ok(val content: ContentSet) : ContentLoad()

    data class Failed(val errors: List<String>) : ContentLoad()
}

object ContentLoader {
    private val json =
        Json {
            ignoreUnknownKeys = false
            isLenient = false
            explicitNulls = true
        }

    fun load(jsonText: String): ContentLoad {
        val dto =
            try {
                json.decodeFromString(ContentSetDto.serializer(), jsonText)
            } catch (ex: SerializationException) {
                return ContentLoad.Failed(listOf("JSON inválido: ${ex.message ?: "erro de formato"}"))
            }
        val errors = mutableListOf<String>()
        val content = mapContent(dto, errors) ?: return ContentLoad.Failed(errors)
        errors += ContentValidator.validate(content)
        return if (errors.isEmpty()) ContentLoad.Ok(content) else ContentLoad.Failed(errors)
    }

    private fun mapContent(
        dto: ContentSetDto,
        errors: MutableList<String>,
    ): ContentSet? {
        val status = signatureStatus(dto.signatureStatus)
        if (status == null) {
            errors += "signature_status inválido: ${dto.signatureStatus}"
        }
        val patterns =
            dto.movementPatterns.map { pattern ->
                MovementPattern(
                    id = pattern.id,
                    nome = pattern.nome,
                    descricao = pattern.descricao,
                    exemplos = pattern.exemplos,
                    articulacoes = pattern.articulacoes,
                )
            }
        val machines =
            dto.machines.map { machine ->
                Machine(
                    id = machine.id,
                    nome = machine.nome,
                    categoria = machine.categoria,
                    familia = machine.familia,
                    grupoSeletor = machine.grupoSeletor,
                    prioridadeSeletor = machine.prioridadeSeletor,
                    padraoOrigemCsv = machine.padraoOrigemCsv,
                    padraoIds = machine.padraoIds,
                )
            }
        val exercises = dto.exercises.mapNotNull { exercise -> mapExercise(exercise, errors) }
        val substitutes = dto.substitutes.mapNotNull { link -> mapSubstitute(link, errors) }
        if (status == null || errors.isNotEmpty()) return null
        return ContentSet(
            schemaVersion = dto.schemaVersion,
            contentVersion = dto.contentVersion,
            signature = dto.signature,
            signatureStatus = status,
            signedBy = dto.signedBy,
            signedAt = dto.signedAt,
            notes = dto.notes,
            equipmentAliases =
                dto.equipmentAliases.map { alias ->
                    EquipmentAlias(id = alias.id, aliasOf = alias.aliasOf, note = alias.note)
                },
            patterns = patterns,
            machines = machines,
            exercises = exercises,
            substitutes = substitutes,
        )
    }

    private fun mapExercise(
        dto: ExerciseDto,
        errors: MutableList<String>,
    ): Exercise? {
        val resistance = resistance(dto.tipoResistencia)
        val level = level(dto.nivel)
        val flag = flag(dto.conservadorFlag)
        val role = role(dto.papel)
        val torque = torque(dto.perfilTorque)
        val review = review(dto.rtReviewStatus)
        if (resistance == null) errors += "${dto.exercicioId}: tipo_resistencia inválido"
        if (level == null) errors += "${dto.exercicioId}: nivel inválido"
        if (flag == null) errors += "${dto.exercicioId}: conservador_flag inválido"
        if (role == null) errors += "${dto.exercicioId}: papel inválido"
        if (torque == null) errors += "${dto.exercicioId}: perfil_torque inválido"
        if (review == null) errors += "${dto.exercicioId}: rt_review_status inválido"
        if (resistance == null || level == null || flag == null || role == null || torque == null || review == null) {
            return null
        }
        return Exercise(
            id = dto.exercicioId,
            nomePt = dto.nomePt,
            sinonimos = dto.sinonimos,
            familiaId = dto.familiaId,
            padraoId = dto.padraoId,
            musculosPrimarios = dto.musculosPrimarios,
            musculosSecundarios = dto.musculosSecundarios,
            equipamentoIds = dto.equipamentoIds,
            tipoResistencia = resistance,
            unilateral = dto.unilateral,
            nivel = level,
            conservadorFlag = flag,
            motivoFlag = dto.motivoFlag,
            precisaRt = dto.precisaRt,
            observacaoRt = dto.observacaoRt,
            fonte = dto.fonte,
            inferencia = dto.inferencia,
            papel = role,
            guiada = dto.guiada,
            perfilTorque = torque,
            resumoExecucao = dto.resumoExecucao,
            rtReviewStatus = review,
        )
    }

    private fun mapSubstitute(
        dto: SubstituteDto,
        errors: MutableList<String>,
    ): ExerciseSubstitute? {
        val tier = tier(dto.tier)
        if (tier == null) {
            errors += "${dto.exercicioId}->${dto.substitutoId}: tier inválido"
            return null
        }
        return ExerciseSubstitute(
            exerciseId = dto.exercicioId,
            substituteId = dto.substitutoId,
            score = dto.score,
            motivo = dto.motivo,
            tier = tier,
            mesmoEquipamento = dto.mesmoEquipamento,
        )
    }

    private fun signatureStatus(value: String): SignatureStatus? =
        when (value) {
            "placeholder" -> SignatureStatus.PLACEHOLDER
            "signed" -> SignatureStatus.SIGNED
            else -> null
        }

    private fun resistance(value: String): ResistanceType? =
        when (value) {
            "selectorized" -> ResistanceType.SELECTORIZED
            "plate_loaded" -> ResistanceType.PLATE_LOADED
            "cabo" -> ResistanceType.CABO
            "livre" -> ResistanceType.LIVRE
            "peso_corporal" -> ResistanceType.PESO_CORPORAL
            "assistida" -> ResistanceType.ASSISTIDA
            "cardio" -> ResistanceType.CARDIO
            "elastico" -> ResistanceType.ELASTICO
            else -> null
        }

    private fun level(value: String): TrainingLevel? =
        when (value) {
            "iniciante" -> TrainingLevel.INICIANTE
            "intermediario" -> TrainingLevel.INTERMEDIARIO
            "avancado" -> TrainingLevel.AVANCADO
            else -> null
        }

    private fun flag(value: String): ConservativeFlag? =
        when (value) {
            "preferir" -> ConservativeFlag.PREFERIR
            "cautela" -> ConservativeFlag.CAUTELA
            "evitar" -> ConservativeFlag.EVITAR
            else -> null
        }

    private fun role(value: String): ExerciseRole? =
        when (value) {
            "composto" -> ExerciseRole.COMPOSTO
            "isolador" -> ExerciseRole.ISOLADOR
            else -> null
        }

    private fun torque(value: String): TorqueProfile? =
        when (value) {
            "L" -> TorqueProfile.L
            "M" -> TorqueProfile.M
            "S" -> TorqueProfile.S
            "ND" -> TorqueProfile.ND
            else -> null
        }

    private fun review(value: String): RtReviewStatus? =
        when (value) {
            "pending" -> RtReviewStatus.PENDING
            "approved" -> RtReviewStatus.APPROVED
            "rejected" -> RtReviewStatus.REJECTED
            else -> null
        }

    private fun tier(value: String): SubstituteTier? =
        when (value) {
            "A" -> SubstituteTier.A
            "B" -> SubstituteTier.B
            "C" -> SubstituteTier.C
            else -> null
        }
}

@Serializable
data class ContentSetDto(
    @SerialName("schema_version") val schemaVersion: Int,
    @SerialName("content_version") val contentVersion: String,
    val signature: String,
    @SerialName("signature_status") val signatureStatus: String,
    @SerialName("signed_by") val signedBy: String? = null,
    @SerialName("signed_at") val signedAt: String? = null,
    val notes: String,
    @SerialName("equipment_aliases") val equipmentAliases: List<AliasDto> = emptyList(),
    @SerialName("movement_patterns") val movementPatterns: List<PatternDto>,
    val machines: List<MachineDto>,
    val exercises: List<ExerciseDto>,
    val substitutes: List<SubstituteDto> = emptyList(),
)

@Serializable
data class AliasDto(
    val id: String,
    @SerialName("alias_of") val aliasOf: String,
    val note: String,
)

@Serializable
data class PatternDto(
    val id: String,
    val nome: String,
    val descricao: String,
    val exemplos: List<String>,
    val articulacoes: List<String>,
)

@Serializable
data class MachineDto(
    val id: String,
    val nome: String,
    val categoria: String,
    val familia: String,
    @SerialName("grupo_seletor") val grupoSeletor: String,
    @SerialName("prioridade_seletor") val prioridadeSeletor: String,
    @SerialName("padrao_origem_csv") val padraoOrigemCsv: String,
    @SerialName("padrao_ids") val padraoIds: List<String>,
)

@Serializable
data class ExerciseDto(
    @SerialName("exercicio_id") val exercicioId: String,
    @SerialName("nome_pt") val nomePt: String,
    val sinonimos: List<String> = emptyList(),
    @SerialName("familia_id") val familiaId: String,
    @SerialName("padrao_id") val padraoId: String,
    @SerialName("musculos_primarios") val musculosPrimarios: List<String>,
    @SerialName("musculos_secundarios") val musculosSecundarios: List<String> = emptyList(),
    @SerialName("equipamento_ids") val equipamentoIds: List<String> = emptyList(),
    @SerialName("tipo_resistencia") val tipoResistencia: String,
    val unilateral: Boolean,
    val nivel: String,
    @SerialName("conservador_flag") val conservadorFlag: String,
    @SerialName("motivo_flag") val motivoFlag: String,
    @SerialName("precisa_rt") val precisaRt: Boolean,
    @SerialName("observacao_rt") val observacaoRt: String? = null,
    val fonte: List<String>,
    val inferencia: Boolean,
    val papel: String,
    val guiada: Boolean,
    @SerialName("perfil_torque") val perfilTorque: String,
    @SerialName("resumo_execucao") val resumoExecucao: String,
    @SerialName("rt_review_status") val rtReviewStatus: String,
)

@Serializable
data class SubstituteDto(
    @SerialName("exercicio_id") val exercicioId: String,
    @SerialName("substituto_id") val substitutoId: String,
    val score: Double,
    val motivo: String,
    val tier: String,
    @SerialName("mesmo_equipamento") val mesmoEquipamento: Boolean,
)
