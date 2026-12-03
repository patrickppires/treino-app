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
    fun birthIsTheFirstScreen() {
        assertEquals(Routes.Birth, GateRouter.route(state(birth = null, age = null)))
    }

    @Test
    fun minorIsBlockedWithoutClaimingACheck() {
        assertEquals(Routes.Blocked, GateRouter.route(state(birth = "2010-01-01", age = 16)))
    }

    @Test
    fun termsComeBeforeHome() {
        assertEquals(
            Routes.Terms,
            GateRouter.route(state(birth = "1990-01-01", age = 36, terms = false)),
        )
    }

    @Test
    fun acceptedTermsOpenHomeWithoutScreeningOrMachines() {
        assertEquals(
            Routes.Home,
            GateRouter.route(state(birth = "1990-01-01", age = 36, terms = true, confirmed = false)),
        )
    }

    @Test
    fun suggestionAsksForMachinesThenPrefsThenConsentThenParq() {
        val adult = state(birth = "1990-01-01", age = 36, terms = true)
        assertEquals(Routes.selector(Routes.PURPOSE_AI), GateRouter.suggestionRoute(adult))
        val withMachines = adult.copy(selectorConfirmed = true)
        assertEquals(Routes.AiPrefs, GateRouter.suggestionRoute(withMachines))
        val withPrefs = withMachines.copy(aiPrefsSet = true)
        assertEquals(Routes.Health, GateRouter.suggestionRoute(withPrefs))
        val withConsent = withPrefs.copy(healthConsentAccepted = true)
        assertEquals(Routes.Parq, GateRouter.suggestionRoute(withConsent))
        val ready =
            withConsent.copy(
                latestScreening = screening(validUntil = "2027-12-02", accepted = false, required = false),
            )
        assertEquals(Routes.Suggestion, GateRouter.suggestionRoute(ready))
    }

    @Test
    fun yesWithoutTermoStaysOnParq() {
        val state =
            state(birth = "1990-01-01", age = 36, terms = true, confirmed = true).copy(
                aiPrefsSet = true,
                healthConsentAccepted = true,
                latestScreening = screening(validUntil = "2027-12-02", accepted = false, required = true),
            )
        assertEquals(Routes.Parq, GateRouter.suggestionRoute(state))
    }

    private fun state(
        birth: String?,
        age: Int?,
        terms: Boolean = false,
        confirmed: Boolean = false,
    ): GateState {
        return GateState(
            selectorConfirmed = confirmed,
            birthDateIso = birth,
            goal = Goal.SAUDE,
            level = TrainingLevel.INICIANTE,
            termsAccepted = terms,
            latestScreening = null,
            today = today,
        ).also {
            if (age != null && birth != null) {
                check(it.ageYears == age)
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
