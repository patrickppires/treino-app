package br.com.malhou.ui

import androidx.navigation.NavHostController
import br.com.malhou.data.GateState
import br.com.malhou.screening.ScreeningPolicy
import kotlinx.datetime.LocalDate

object Routes {
    const val Selector = "selector"
    const val Review = "review"
    const val Birth = "birth"
    const val Parq = "parq"
    const val Termo = "termo"
    const val Blocked = "blocked"
    const val Home = "home"
    const val Profile = "profile"
    const val Picker = "picker/{workoutId}"
    const val Active = "active/{workoutId}"
    const val Samu = "samu/{workoutId}"
    const val History = "history"
    const val HistoryDetail = "history/{workoutId}"
    const val Suggestion = "suggestion"

    fun picker(id: String) = "picker/$id"

    fun active(id: String) = "active/$id"

    fun samu(id: String) = "samu/$id"

    fun historyDetail(id: String) = "history/$id"
}

object GateRouter {
    fun route(state: GateState): String {
        if (!state.selectorConfirmed) return Routes.Selector
        val age = state.ageYears
        if (state.birthDateIso == null || age == null) return Routes.Birth
        if (age < ScreeningPolicy.MIN_AGE) return Routes.Blocked
        val screening = state.latestScreening
        val expired =
            screening != null &&
                ScreeningPolicy.needsRescreen(LocalDate.parse(screening.validUntilIso), state.today)
        if (screening == null || expired || (screening.requiresTermo && !screening.termoAccepted)) {
            return Routes.Parq
        }
        return Routes.Home
    }
}

fun NavHostController.resetTo(route: String) {
    navigate(route) {
        popUpTo(graph.id) { inclusive = true }
        launchSingleTop = true
    }
}
