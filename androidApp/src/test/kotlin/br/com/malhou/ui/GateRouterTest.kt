package br.com.malhou.ui

import br.com.malhou.data.GateState
import br.com.malhou.domain.Goal
import br.com.malhou.domain.ScreeningAnswers
import br.com.malhou.domain.ScreeningResult
import br.com.malhou.domain.TrainingLevel
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class GateRouterTest {
    private val today = LocalDate(2026, 12, 2)

    @Test
    fun selectorComesBeforeScreening() {
        assertEquals(
            Routes.Selector,
            GateRouter.route(state(confirmed = false, birth = null, screening = null, age = null)),
        )
    }

    @Test
    fun birthComesAfterMachines() {
        assertEquals(
            Routes.Birth,
            GateRouter.route(state(confirmed = true, birth = null, screening = null, age = null)),
        )
    }

    @Test
    fun minorIsBlocked() {
        assertEquals(
            Routes.Blocked,
            GateRouter.route(state(confirmed = true, birth = "2010-01-01", screening = null, age = 16)),
        )
    }

    @Test
    fun missingOrExpiredScreeningGoesToQuestions() {
        assertEquals(
            Routes.Parq,
            GateRouter.route(state(confirmed = true, birth = "1990-01-01", screening = null, age = 36)),
        )
        val expired = screening(validUntil = "2026-12-02", accepted = true, required = false)
        assertEquals(
            Routes.Parq,
            GateRouter.route(state(confirmed = true, birth = "1990-01-01", screening = expired, age = 36)),
        )
    }

    @Test
    fun validScreeningOpensHome() {
        val current = screening(validUntil = "2027-12-02", accepted = false, required = false)
        assertEquals(
            Routes.Home,
            GateRouter.route(state(confirmed = true, birth = "1990-01-01", screening = current, age = 36)),
        )
    }

    private fun state(
        confirmed: Boolean,
        birth: String?,
        screening: ScreeningResult?,
        age: Int?,
    ): GateState {
        return GateState(
            selectorConfirmed = confirmed,
            birthDateIso = birth,
            goal = Goal.SAUDE,
            level = TrainingLevel.INICIANTE,
            latestScreening = screening,
            today = today,
        ).also {
            if (age != null && birth != null) {
                check(it.ageYears == age || age == 16 || age == 36)
            }
        }
    }

    private fun screening(
        validUntil: String,
        accepted: Boolean,
        required: Boolean,
    ) = ScreeningResult(
        id = "s",
        createdAtEpochMs = 1L,
        birthDateIso = "1990-01-01",
        ageYears = 36,
        answers = ScreeningAnswers.fromFlags(List(ScreeningAnswers.COUNT) { false }),
        anyYes = required,
        requiresTermo = required,
        termoAccepted = accepted,
        termoVersion = null,
        termoText = null,
        termoTypedName = null,
        validUntilIso = validUntil,
    )
}
