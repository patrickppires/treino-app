package br.com.malhou

import br.com.malhou.domain.ConservativeFlag
import br.com.malhou.domain.ContentSet
import br.com.malhou.domain.Exercise
import br.com.malhou.domain.ExerciseRole
import br.com.malhou.domain.ExerciseSubstitute
import br.com.malhou.domain.Machine
import br.com.malhou.domain.MovementPattern
import br.com.malhou.domain.ResistanceType
import br.com.malhou.domain.RtReviewStatus
import br.com.malhou.domain.ScreeningAnswers
import br.com.malhou.domain.ScreeningResult
import br.com.malhou.domain.SignatureStatus
import br.com.malhou.domain.TorqueProfile
import br.com.malhou.domain.TrainingLevel

internal fun exercise(
    id: String,
    pattern: String,
    equipment: List<String> = emptyList(),
    flag: ConservativeFlag = ConservativeFlag.PREFERIR,
    level: TrainingLevel = TrainingLevel.INICIANTE,
    status: RtReviewStatus = RtReviewStatus.APPROVED,
    role: ExerciseRole = ExerciseRole.COMPOSTO,
    guided: Boolean = equipment.isNotEmpty(),
    name: String = id,
): Exercise =
    Exercise(
        id = id,
        nomePt = name,
        sinonimos = emptyList(),
        familiaId = "familia",
        padraoId = pattern,
        musculosPrimarios = listOf("quadriceps"),
        musculosSecundarios = emptyList(),
        equipamentoIds = equipment,
        tipoResistencia = if (equipment.isEmpty()) ResistanceType.PESO_CORPORAL else ResistanceType.SELECTORIZED,
        unilateral = false,
        nivel = level,
        conservadorFlag = flag,
        motivoFlag = "teste",
        precisaRt = false,
        observacaoRt = null,
        fonte = listOf("teste"),
        inferencia = true,
        papel = role,
        guiada = guided,
        perfilTorque = TorqueProfile.ND,
        resumoExecucao = "teste",
        rtReviewStatus = status,
    )

internal fun testContent(
    exercises: List<Exercise>,
    substitutes: List<ExerciseSubstitute> = emptyList(),
): ContentSet =
    ContentSet(
        schemaVersion = 1,
        contentVersion = "0.0.1",
        signature = "unsigned-placeholder",
        signatureStatus = SignatureStatus.PLACEHOLDER,
        signedBy = null,
        signedAt = null,
        notes = "conteúdo sintético de teste",
        equipmentAliases = emptyList(),
        patterns =
            listOf(
                MovementPattern("EXT_JOELHO", "Extensão", "d", emptyList(), emptyList()),
                MovementPattern("JOELHO_EMPURRAR", "Empurrar", "d", emptyList(), emptyList()),
                MovementPattern("EMP_H", "Empurrar horizontal", "d", emptyList(), emptyList()),
            ),
        machines =
            listOf(
                Machine("M1", "M1", "c", "f", "g", "P0", "origem", listOf("EXT_JOELHO")),
                Machine("M2", "M2", "c", "f", "g", "P0", "origem", listOf("JOELHO_EMPURRAR")),
            ),
        exercises = exercises,
        substitutes = substitutes,
    )

internal fun answers(vararg yesIndexes: Int): ScreeningAnswers {
    val flags = MutableList(ScreeningAnswers.COUNT) { index -> index in yesIndexes }
    return ScreeningAnswers.fromFlags(flags)
}

internal fun screeningRecord(
    id: String,
    birthDateIso: String = "1990-01-01",
    createdAtEpochMs: Long = 1L,
): ScreeningResult =
    ScreeningResult(
        id = id,
        createdAtEpochMs = createdAtEpochMs,
        birthDateIso = birthDateIso,
        ageYears = 30,
        answers = answers(),
        anyYes = false,
        requiresTermo = false,
        termoAccepted = false,
        termoVersion = null,
        termoText = null,
        termoTypedName = null,
        validUntilIso = "2027-01-01",
    )
