package br.com.malhou.screening

import br.com.malhou.domain.ScreeningAnswers
import br.com.malhou.domain.TrainingLevel
import br.com.malhou.domain.TrainingProfile
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.yearsUntil

data class ScreeningAssessment(
    val ageYears: Int,
    val blockedMinor: Boolean,
    val anyYes: Boolean,
    val requiresTermo: Boolean,
    val termoSatisfied: Boolean,
    val aiAllowed: Boolean,
    val profile: TrainingProfile,
    val validUntil: LocalDate,
    val canLogWorkout: Boolean,
)

object ScreeningPolicy {
    const val MIN_AGE: Int = 18
    const val AI_MAX_AGE: Int = 69
    const val RESCREEN_MONTHS: Int = 12
    const val MIN_TYPED_NAME: Int = 5
    const val TERMO_VERSION: String = "termo-responsabilidade-1"

    val termoText: String =
        """
        Termo de responsabilidade (versão $TERMO_VERSION)

        Você marcou sim em pelo menos uma resposta do questionário.

        A sugestão de treino, quando existir, seguirá um perfil conservador:
        menos séries, mais repetições em reserva e exercícios de menor exigência,
        dentro das máquinas que você marcou.

        Isso não substitui uma avaliação de saúde. Se um médico orientou limitar atividade, siga essa orientação.

        Ao aceitar, você declara que:
        - as respostas são verdadeiras;
        - vai parar na hora se sentir dor no peito, tontura, falta de ar ou mal-estar;
        - nesse caso vai pedir ajuda e pode ligar para o SAMU 192;
        - o registro manual do treino continua sob sua responsabilidade.

        O texto aceito fica salvo neste aparelho, com a data e o seu nome,
        e não é apagado quando você responder de novo.
        """.trimIndent()

    fun ageYears(
        birthDate: LocalDate,
        today: LocalDate,
    ): Int = birthDate.yearsUntil(today)

    fun aiAllowed(ageYears: Int): Boolean = ageYears in MIN_AGE..AI_MAX_AGE

    fun resolveProfile(
        anyYes: Boolean,
        level: TrainingLevel,
    ): TrainingProfile {
        if (anyYes || level == TrainingLevel.INICIANTE) return TrainingProfile.CONSERVADOR
        return TrainingProfile.NORMAL
    }

    fun isAcceptableTypedName(name: String): Boolean = name.trim().length >= MIN_TYPED_NAME

    fun isUsableBirthDate(
        birthDate: LocalDate,
        today: LocalDate,
    ): Boolean = birthDate <= today

    fun needsRescreen(
        validUntil: LocalDate,
        today: LocalDate,
    ): Boolean = today >= validUntil

    fun assess(
        birthDate: LocalDate,
        today: LocalDate,
        answers: ScreeningAnswers,
        level: TrainingLevel,
        termoAccepted: Boolean,
        termoTypedName: String?,
        screenedOn: LocalDate = today,
    ): ScreeningAssessment {
        val age = ageYears(birthDate, today)
        val blocked = age < MIN_AGE
        val anyYes = answers.anyYes
        val requiresTermo = !blocked && anyYes && age in MIN_AGE..AI_MAX_AGE
        val termoSatisfied =
            !requiresTermo ||
                (termoAccepted && isAcceptableTypedName(termoTypedName.orEmpty()))
        return ScreeningAssessment(
            ageYears = age,
            blockedMinor = blocked,
            anyYes = anyYes,
            requiresTermo = requiresTermo,
            termoSatisfied = termoSatisfied,
            aiAllowed = aiAllowed(age),
            profile = resolveProfile(anyYes, level),
            validUntil = screenedOn.plus(DatePeriod(months = RESCREEN_MONTHS)),
            canLogWorkout = !blocked && termoSatisfied,
        )
    }

    fun utcMillisToDate(millis: Long): LocalDate =
        Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date
}
