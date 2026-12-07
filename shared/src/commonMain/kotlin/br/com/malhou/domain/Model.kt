package br.com.malhou.domain

import kotlinx.serialization.Serializable

object DefaultGym {
    const val ID: String = "gym-local"
}

enum class TrainingLevel(val rank: Int) {
    INICIANTE(0),
    INTERMEDIARIO(1),
    AVANCADO(2),
}

enum class Goal {
    HIPERTROFIA,
    FORCA,
    EMAGRECIMENTO,
    SAUDE,
}

enum class TrainingProfile {
    NORMAL,
    CONSERVADOR,
}

enum class ConservativeFlag(val rank: Int) {
    PREFERIR(0),
    CAUTELA(1),
    EVITAR(2),
}

enum class ResistanceType {
    SELECTORIZED,
    PLATE_LOADED,
    CABO,
    LIVRE,
    PESO_CORPORAL,
    ASSISTIDA,
    CARDIO,
    ELASTICO,
}

enum class ExerciseRole {
    COMPOSTO,
    ISOLADOR,
}

enum class TorqueProfile {
    L,
    M,
    S,
    ND,
}

enum class RtReviewStatus {
    PENDING,
    APPROVED,
    REJECTED,
}

enum class SubstituteTier(val rank: Int) {
    A(0),
    B(1),
    C(2),
}

enum class SignatureStatus {
    PLACEHOLDER,
    SIGNED,
}

enum class WorkoutStatus {
    ACTIVE,
    FINISHED,
    STOPPED_SYMPTOMS,
}

data class MovementPattern(
    val id: String,
    val nome: String,
    val descricao: String,
    val exemplos: List<String>,
    val articulacoes: List<String>,
)

data class Machine(
    val id: String,
    val nome: String,
    val categoria: String,
    val familia: String,
    val grupoSeletor: String,
    val prioridadeSeletor: String,
    val padraoOrigemCsv: String,
    val padraoIds: List<String>,
)

data class Exercise(
    val id: String,
    val nomePt: String,
    val sinonimos: List<String>,
    val familiaId: String,
    val padraoId: String,
    val musculosPrimarios: List<String>,
    val musculosSecundarios: List<String>,
    // Todos os IDs são exigidos ao mesmo tempo. Vazio só com peso corporal.
    val equipamentoIds: List<String>,
    val tipoResistencia: ResistanceType,
    val unilateral: Boolean,
    val nivel: TrainingLevel,
    val conservadorFlag: ConservativeFlag,
    val motivoFlag: String,
    val precisaRt: Boolean,
    val observacaoRt: String?,
    val fonte: List<String>,
    val inferencia: Boolean,
    val papel: ExerciseRole,
    val guiada: Boolean,
    val perfilTorque: TorqueProfile,
    val resumoExecucao: String,
    val rtReviewStatus: RtReviewStatus,
)

data class ExerciseSubstitute(
    val exerciseId: String,
    val substituteId: String,
    val score: Double,
    val motivo: String,
    val tier: SubstituteTier,
    val mesmoEquipamento: Boolean,
)

data class EquipmentAlias(
    val id: String,
    val aliasOf: String,
    val note: String,
)

data class ContentSet(
    val schemaVersion: Int,
    val contentVersion: String,
    val signature: String,
    val signatureStatus: SignatureStatus,
    val signedBy: String?,
    val signedAt: String?,
    val notes: String,
    val equipmentAliases: List<EquipmentAlias>,
    val patterns: List<MovementPattern>,
    val machines: List<Machine>,
    val exercises: List<Exercise>,
    val substitutes: List<ExerciseSubstitute>,
)

data class Gym(
    val id: String,
    val nome: String,
)

data class MachineChoice(
    val machineId: String,
    val hasMachine: Boolean,
    val updatedAtEpochMs: Long,
)

data class UserMachineList(
    val gymId: String,
    val choices: List<MachineChoice>,
    val confirmed: Boolean,
)

@Serializable
data class ScreeningAnswers(
    val heartConditionToldByDoctor: Boolean,
    val chestPainDuringActivity: Boolean,
    val chestPainAtRestLastMonth: Boolean,
    val dizzinessOrBlackout: Boolean,
    val boneOrJointProblem: Boolean,
    val heartOrBpMedication: Boolean,
    val otherReasonToAvoidActivity: Boolean,
    val pregnant: Boolean,
    val recentSurgery: Boolean,
    val currentInjury: Boolean,
) {
    val flags: List<Boolean>
        get() =
            listOf(
                heartConditionToldByDoctor,
                chestPainDuringActivity,
                chestPainAtRestLastMonth,
                dizzinessOrBlackout,
                boneOrJointProblem,
                heartOrBpMedication,
                otherReasonToAvoidActivity,
                pregnant,
                recentSurgery,
                currentInjury,
            )

    val anyYes: Boolean
        get() = flags.any { it }

    companion object {
        const val COUNT: Int = 10

        fun fromFlags(flags: List<Boolean>): ScreeningAnswers {
            require(flags.size == COUNT)
            return ScreeningAnswers(
                heartConditionToldByDoctor = flags[0],
                chestPainDuringActivity = flags[1],
                chestPainAtRestLastMonth = flags[2],
                dizzinessOrBlackout = flags[3],
                boneOrJointProblem = flags[4],
                heartOrBpMedication = flags[5],
                otherReasonToAvoidActivity = flags[6],
                pregnant = flags[7],
                recentSurgery = flags[8],
                currentInjury = flags[9],
            )
        }
    }
}

data class ScreeningResult(
    val id: String,
    val createdAtEpochMs: Long,
    val birthDateIso: String,
    val ageYears: Int,
    val answers: ScreeningAnswers,
    val anyYes: Boolean,
    val requiresTermo: Boolean,
    val termoAccepted: Boolean,
    val termoVersion: String?,
    val termoText: String?,
    val termoTypedName: String?,
    val validUntilIso: String,
)

data class Workout(
    val id: String,
    val gymId: String,
    val routineId: String? = null,
    val startedAtEpochMs: Long,
    val endedAtEpochMs: Long?,
    val status: WorkoutStatus,
)

data class WorkoutExerciseRef(
    val workoutId: String,
    val exerciseId: String,
    val exerciseName: String,
    val orderIndex: Int,
    // Descanso deste exercício; cada um pode ter o seu.
    val restSeconds: Int = DEFAULT_REST_SECONDS,
    // Exercícios com o mesmo groupId formam bi-set/tri-set e são feitos em sequência.
    val groupId: String? = null,
    // Metas vindas da ficha (0 = sem meta: treino livre).
    val targetSets: Int = 0,
    val targetReps: Int? = null,
    val targetLoadKg: Double? = null,
) {
    companion object {
        const val DEFAULT_REST_SECONDS = 90
    }
}

/** Como a série foi feita. DROP e REST_PAUSE continuam a série anterior. */
enum class SetKind {
    WARMUP,
    WORK,
    FAILURE,
    DROP,
    REST_PAUSE,
    ;

    val continuesPrevious: Boolean get() = this == DROP || this == REST_PAUSE
}

data class WorkoutSetLog(
    val id: String,
    val workoutId: String,
    val exerciseId: String,
    val exerciseName: String,
    val orderIndex: Int,
    // Aquecimento usa 0; séries válidas contam a partir de 1.
    val setNumber: Int,
    val reps: Int,
    val loadKg: Double?,
    val loggedAtEpochMs: Long,
    val kind: SetKind = SetKind.WORK,
    // 0 na série principal; 1, 2… nos drops/rest-pause da mesma série (ou na ordem dos aquecimentos).
    val subIndex: Int = 0,
)
