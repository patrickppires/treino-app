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
    const val TERMO_VERSION: String = "anexo-ii-lei-16724-2018"
    const val TERMS_VERSION: String = "termos-uso-1"
    const val HEALTH_CONSENT_VERSION: String = "consent-saude-1"
    const val PARQ_COUNT: Int = 7
    const val EXTRA_COUNT: Int = 3

    const val PARQ_TITLE: String = "Questionário de Prontidão para Atividade Física (PAR-Q)"

    const val PARQ_PREAMBLE: String =
        "Este questionário tem o objetivo de identificar a necessidade de avaliação " +
            "por um médico antes do início da atividade física. " +
            "Caso você responda “SIM” a uma ou mais perguntas, converse com seu médico " +
            "ANTES de aumentar seu nível atual de atividade física. " +
            "Mencione este questionário e as perguntas às quais você respondeu “SIM”. " +
            "Por favor, assinale “SIM” ou “NÃO” às seguintes perguntas:"

    val parqQuestions: List<String> =
        listOf(
            "Algum médico já disse que você possui algum problema de coração e que só deveria " +
                "realizar atividade física supervisionado por profissionais de saúde?",
            "Você sente dores no peito quando pratica atividade física?",
            "No último mês, você sentiu dores no peito quando praticou atividade física?",
            "Você apresenta desequilíbrio devido à tontura e/ou perda de consciência?",
            "Você possui algum problema ósseo ou articular que poderia ser piorado pela atividade física?",
            "Você toma atualmente algum medicamento para pressão arterial e/ou problema de coração?",
            "Sabe de alguma outra razão pela qual você não deve praticar atividade física?",
        )

    val extraQuestions: List<String> =
        listOf(
            "Você está grávida?",
            "Você passou por cirurgia nos últimos 6 meses?",
            "Você tem uma lesão que dói ou limita algum movimento?",
        )

    val termoText: String =
        """
        Termo de Responsabilidade para Prática de Atividade Física (versão $TERMO_VERSION)

        Estou ciente de que é recomendável conversar com um médico antes de aumentar meu nível atual de atividade física, por ter respondido “SIM” a uma ou mais perguntas do “Questionário de Prontidão para Atividade Física” (PAR-Q). Assumo plena responsabilidade por qualquer atividade física praticada sem o atendimento a essa recomendação.

        O nome abaixo fica visível para você conferir. O aceite, o nome, a data, a hora e esta versão ficam salvos neste aparelho e não são apagados quando você responder de novo.
        """.trimIndent()

    init {
        check(parqQuestions.size == PARQ_COUNT)
        check(extraQuestions.size == EXTRA_COUNT)
    }

    fun showsSamu(answers: ScreeningAnswers): Boolean =
        answers.chestPainDuringActivity ||
            answers.chestPainAtRestLastMonth ||
            answers.dizzinessOrBlackout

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
            canLogWorkout = !blocked,
        )
    }

    fun utcMillisToDate(millis: Long): LocalDate =
        Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.UTC).date
}
