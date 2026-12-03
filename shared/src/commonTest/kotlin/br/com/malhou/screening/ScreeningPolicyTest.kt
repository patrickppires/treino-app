package br.com.malhou.screening

import br.com.malhou.answers
import br.com.malhou.domain.TrainingLevel
import br.com.malhou.domain.TrainingProfile
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ScreeningPolicyTest {
    private val today = LocalDate(2026, 12, 2)

    @Test
    fun underEighteenIsBlocked() {
        val assessment = assess(LocalDate(2008, 12, 3), answers())
        assertEquals(17, assessment.ageYears)
        assertTrue(assessment.blockedMinor)
        assertFalse(assessment.canLogWorkout)
        assertFalse(assessment.aiAllowed)
    }

    @Test
    fun eighteenthBirthdayIsAllowed() {
        val assessment = assess(LocalDate(2008, 12, 2), answers(), TrainingLevel.INTERMEDIARIO)
        assertEquals(18, assessment.ageYears)
        assertFalse(assessment.blockedMinor)
        assertTrue(assessment.canLogWorkout)
        assertTrue(assessment.aiAllowed)
        assertEquals(TrainingProfile.NORMAL, assessment.profile)
    }

    @Test
    fun ageSixtyNineKeepsSuggestionAndSeventyDisablesIt() {
        assertTrue(assess(LocalDate(1956, 12, 3), answers(), TrainingLevel.INTERMEDIARIO).aiAllowed)
        val seventy = assess(LocalDate(1956, 12, 2), answers(0), TrainingLevel.INTERMEDIARIO)
        assertEquals(70, seventy.ageYears)
        assertFalse(seventy.aiAllowed)
        assertFalse(seventy.requiresTermo)
        assertTrue(seventy.canLogWorkout)
        assertEquals(TrainingProfile.CONSERVADOR, seventy.profile)
    }

    @Test
    fun anyYesBetween18And69RequiresTermoAndConservativeProfile() {
        val open = assess(LocalDate(1990, 6, 1), answers(1), termoAccepted = false, name = null)
        assertTrue(open.anyYes)
        assertTrue(open.requiresTermo)
        assertFalse(open.termoSatisfied)
        assertTrue(open.canLogWorkout)
        assertEquals(TrainingProfile.CONSERVADOR, open.profile)

        val accepted = assess(LocalDate(1990, 6, 1), answers(1), termoAccepted = true, name = "Maria")
        assertTrue(accepted.canLogWorkout)
    }

    @Test
    fun extraQuestionsCountAsYes() {
        val pregnant = assess(LocalDate(1992, 1, 1), answers(7))
        val surgery = assess(LocalDate(1992, 1, 1), answers(8))
        val injury = assess(LocalDate(1992, 1, 1), answers(9))
        assertTrue(pregnant.requiresTermo && surgery.requiresTermo && injury.requiresTermo)
    }

    @Test
    fun allNoBeginnerIsConservativeAndIntermediateIsNormal() {
        val beginner = assess(LocalDate(1990, 1, 1), answers(), TrainingLevel.INICIANTE)
        val intermediate = assess(LocalDate(1990, 1, 1), answers(), TrainingLevel.INTERMEDIARIO)
        assertEquals(TrainingProfile.CONSERVADOR, beginner.profile)
        assertFalse(beginner.requiresTermo)
        assertEquals(TrainingProfile.NORMAL, intermediate.profile)
    }

    @Test
    fun chestPainOrDizzinessAnswersShowSamu() {
        assertFalse(ScreeningPolicy.showsSamu(answers()))
        assertFalse(ScreeningPolicy.showsSamu(answers(0)))
        assertTrue(ScreeningPolicy.showsSamu(answers(1)))
        assertTrue(ScreeningPolicy.showsSamu(answers(2)))
        assertTrue(ScreeningPolicy.showsSamu(answers(3)))
        assertFalse(ScreeningPolicy.showsSamu(answers(4)))
        assertEquals(7, ScreeningPolicy.parqQuestions.size)
        assertTrue(ScreeningPolicy.parqQuestions[1].contains("dores no peito quando pratica"))
    }

    @Test
    fun shortNameDoesNotAcceptTermo() {
        assertFalse(ScreeningPolicy.isAcceptableTypedName("Ana"))
        assertFalse(ScreeningPolicy.isAcceptableTypedName("  Ana "))
        assertTrue(ScreeningPolicy.isAcceptableTypedName("Maria"))
    }

    @Test
    fun rescreenStartsOnTheAnniversary() {
        val screenedOn = LocalDate(2025, 12, 2)
        val until = assess(LocalDate(1990, 1, 1), answers(), screenedOn = screenedOn).validUntil
        assertEquals(LocalDate(2026, 12, 2), until)
        assertFalse(ScreeningPolicy.needsRescreen(until, LocalDate(2026, 12, 1)))
        assertTrue(ScreeningPolicy.needsRescreen(until, LocalDate(2026, 12, 2)))
    }

    @Test
    fun futureBirthDateIsNotUsable() {
        assertFalse(ScreeningPolicy.isUsableBirthDate(LocalDate(2026, 12, 3), today))
        assertTrue(ScreeningPolicy.isUsableBirthDate(today, today))
    }

    @Test
    fun leapDayBirthday() {
        assertEquals(17, ScreeningPolicy.ageYears(LocalDate(2004, 2, 29), LocalDate(2022, 2, 28)))
        assertEquals(18, ScreeningPolicy.ageYears(LocalDate(2004, 2, 29), LocalDate(2022, 3, 1)))
    }

    @Test
    fun utcMillisIsTheUtcDate() {
        assertEquals(LocalDate(1970, 1, 1), ScreeningPolicy.utcMillisToDate(0))
    }

    private fun assess(
        birth: LocalDate,
        answers: br.com.malhou.domain.ScreeningAnswers,
        level: TrainingLevel = TrainingLevel.INICIANTE,
        termoAccepted: Boolean = false,
        name: String? = null,
        screenedOn: LocalDate = today,
    ) = ScreeningPolicy.assess(
        birthDate = birth,
        today = today,
        answers = answers,
        level = level,
        termoAccepted = termoAccepted,
        termoTypedName = name,
        screenedOn = screenedOn,
    )
}
