package br.com.malhou.ui

import androidx.navigation.NavHostController
import br.com.malhou.data.GateState
import br.com.malhou.screening.ScreeningPolicy
import kotlinx.datetime.LocalDate

object Routes {
    const val PURPOSE_AI = "ai"
    const val PURPOSE_EDIT = "edit"
    const val Selector = "selector?purpose={purpose}"
    const val Review = "review"
    const val Birth = "birth"
    const val Terms = "terms"
    const val Health = "health"
    const val AiPrefs = "ai-prefs"
    const val Parq = "parq"
    const val Extras = "extras"
    const val Termo = "termo"
    const val Blocked = "blocked"
    const val Home = "home"
    const val Profile = "profile"
    const val Licenses = "licenses"
    const val Picker = "picker/{workoutId}"
    const val Active = "active/{workoutId}"
    const val History = "history"
    const val HistoryDetail = "history/{workoutId}"
    const val Suggestion = "suggestion"
    const val Routines = "routines"
    const val RoutineEdit = "routine/{routineId}"
    const val RoutinePicker = "routine/{routineId}/add"
    const val Done = "done/{workoutId}"
    const val Templates = "templates"

    fun routineEdit(id: String) = "routine/$id"

    fun routinePicker(id: String) = "routine/$id/add"

    fun done(id: String) = "done/$id"

    fun selector(purpose: String) = "selector?purpose=$purpose"

    fun picker(id: String) = "picker/$id"

    fun active(id: String) = "active/$id"

    fun historyDetail(id: String) = "history/$id"
}

object GateRouter {
    fun route(state: GateState): String {
        val age = state.ageYears
        if (state.birthDateIso == null || age == null) return Routes.Birth
        if (age < ScreeningPolicy.MIN_AGE) return Routes.Blocked
        if (!state.termsAccepted) return Routes.Terms
        return Routes.Home
    }

    fun suggestionRoute(state: GateState): String {
        val age = state.ageYears
        if (age == null || !ScreeningPolicy.aiAllowed(age)) return Routes.Home
        if (!state.selectorConfirmed) return Routes.selector(Routes.PURPOSE_AI)
        if (!state.aiPrefsSet) return Routes.AiPrefs
        if (!state.healthConsentAccepted) return Routes.Health
        if (!screeningReady(state)) return Routes.Parq
        return Routes.Suggestion
    }

    fun screeningReady(state: GateState): Boolean {
        val screening = state.latestScreening ?: return false
        if (ScreeningPolicy.needsRescreen(LocalDate.parse(screening.validUntilIso), state.today)) return false
        return !screening.requiresTermo || screening.termoAccepted
    }
}

fun NavHostController.resetTo(route: String) {
    navigate(route) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}
