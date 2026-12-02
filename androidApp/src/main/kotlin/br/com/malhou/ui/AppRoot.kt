package br.com.malhou.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import br.com.malhou.R
import br.com.malhou.data.BirthDateSave
import br.com.malhou.data.GateState
import br.com.malhou.data.MalhouRepository
import br.com.malhou.domain.TrainingProfile
import br.com.malhou.domain.WorkoutStatus
import br.com.malhou.rules.RulesEngine
import br.com.malhou.rules.SuggestionRequest
import br.com.malhou.screening.ScreeningPolicy
import br.com.malhou.ui.home.HomeScreen
import br.com.malhou.ui.profile.ProfileScreen
import br.com.malhou.ui.screening.BirthDateScreen
import br.com.malhou.ui.screening.BlockedScreen
import br.com.malhou.ui.screening.ParqScreen
import br.com.malhou.ui.screening.ScreeningNext
import br.com.malhou.ui.screening.ScreeningViewModel
import br.com.malhou.ui.screening.TermoScreen
import br.com.malhou.ui.selector.ReviewScreen
import br.com.malhou.ui.selector.SelectorScreen
import br.com.malhou.ui.selector.SelectorViewModel
import br.com.malhou.ui.suggestion.SuggestionScreen
import br.com.malhou.ui.workout.ActiveWorkoutScreen
import br.com.malhou.ui.workout.HistoryDetailScreen
import br.com.malhou.ui.workout.HistoryRowUi
import br.com.malhou.ui.workout.HistoryScreen
import br.com.malhou.ui.workout.PickerRow
import br.com.malhou.ui.workout.PickerScreen
import br.com.malhou.ui.workout.SamuScreen
import br.com.malhou.workout.SetCheck
import kotlinx.coroutines.launch

@Composable
fun AppRoot(repo: MalhouRepository) {
    var gate by remember { mutableStateOf<GateState?>(null) }
    LaunchedEffect(repo) {
        repo.observeGate().collect { gate = it }
    }
    if (gate == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }
    val start = remember { GateRouter.route(gate!!) }
    val nav = rememberNavController()
    val activity = LocalContext.current as ComponentActivity
    val scope = rememberCoroutineScope()
    val selectorVm: SelectorViewModel =
        viewModel(
            viewModelStoreOwner = activity,
            factory = vmFactory { SelectorViewModel(repo) },
        )
    val screeningVm: ScreeningViewModel =
        viewModel(
            viewModelStoreOwner = activity,
            factory = vmFactory { ScreeningViewModel(repo) },
        )
    val gymName = stringResource(R.string.gym_name)

    NavHost(navController = nav, startDestination = start) {
        composable(Routes.Selector) {
            val state by selectorVm.ui.collectAsState()
            SelectorScreen(
                gymName = gymName,
                state = state,
                onSwipe = selectorVm::decide,
                onUndo = selectorVm::undo,
                onReview = { nav.navigate(Routes.Review) },
            )
        }
        composable(Routes.Review) {
            val state by selectorVm.ui.collectAsState()
            ReviewScreen(
                machines = repo.catalog.orderedMachines,
                choices = state?.choices.orEmpty(),
                onToggle = selectorVm::setChoice,
                onConfirm = { markRest ->
                    scope.launch {
                        selectorVm.confirm(markRest)
                        nav.resetTo(GateRouter.route(repo.snapshot()))
                    }
                },
                onBack = { nav.popBackStack() },
            )
        }
        composable(Routes.Birth) {
            val current = gate
            var future = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
            BirthDateScreen(
                existingIso = current?.birthDateIso,
                errorFuture = future.value,
                onConfirm = { iso ->
                    scope.launch {
                        when (repo.saveBirthDate(iso)) {
                            BirthDateSave.REJECTED_FUTURE -> future.value = true
                            BirthDateSave.REJECTED_DIFFERENT -> Unit
                            BirthDateSave.SAVED, BirthDateSave.UNCHANGED ->
                                nav.resetTo(GateRouter.route(repo.snapshot()))
                        }
                    }
                },
            )
        }
        composable(Routes.Parq) {
            val step by screeningVm.step.collectAsState()
            LaunchedEffect(Unit) { screeningVm.prepare() }
            ParqScreen(
                index = step,
                onAnswer = { yes ->
                    when (screeningVm.answer(yes)) {
                        ScreeningNext.TERMO -> nav.navigate(Routes.Termo)
                        ScreeningNext.SAVE ->
                            scope.launch {
                                screeningVm.saveWithoutTermo()
                                nav.resetTo(GateRouter.route(repo.snapshot()))
                            }
                        ScreeningNext.STAY -> Unit
                    }
                },
                onBack = { if (!screeningVm.back()) nav.popBackStack() },
            )
        }
        composable(Routes.Termo) {
            val name by screeningVm.name.collectAsState()
            val checked by screeningVm.checked.collectAsState()
            val nameError by screeningVm.nameError.collectAsState()
            TermoScreen(
                name = name,
                checked = checked,
                nameError = nameError,
                onName = screeningVm::updateName,
                onChecked = screeningVm::updateChecked,
                onAccept = {
                    scope.launch {
                        if (screeningVm.acceptTermo()) {
                            nav.resetTo(GateRouter.route(repo.snapshot()))
                        }
                    }
                },
            )
        }
        composable(Routes.Blocked) { BlockedScreen() }
        composable(Routes.Home) {
            HomeRoute(repo = repo, onLog = { id, empty ->
                if (empty) nav.navigate(Routes.picker(id)) else nav.navigate(Routes.active(id))
            }, onSuggest = {
                nav.navigate(
                    Routes.Suggestion,
                )
            }, onMachines = { nav.navigate(Routes.Review) }, onHistory = {
                nav.navigate(Routes.History)
            }, onProfile = { nav.navigate(Routes.Profile) })
        }
        composable(Routes.Profile) {
            val current by repo.observeGate().collectAsState(initial = gate)
            val state = current ?: return@composable
            val screening = state.latestScreening
            val profile =
                if (screening == null) {
                    TrainingProfile.CONSERVADOR
                } else {
                    ScreeningPolicy.resolveProfile(screening.anyYes, state.level)
                }
            ProfileScreen(
                birthDateIso = state.birthDateIso,
                goal = state.goal,
                level = state.level,
                profile = profile,
                onGoal = { scope.launch { repo.updateGoalLevel(it, state.level) } },
                onLevel = { scope.launch { repo.updateGoalLevel(state.goal, it) } },
                onBack = { nav.popBackStack() },
            )
        }
        composable(Routes.Picker, listOf(navArgument("workoutId") { type = NavType.StringType })) { entry ->
            val workoutId = entry.arguments?.getString("workoutId") ?: return@composable
            PickerRoute(repo, workoutId, onBack = { nav.popBackStack() }, onAdded = {
                nav.navigate(Routes.active(workoutId)) {
                    popUpTo(Routes.picker(workoutId)) { inclusive = true }
                }
            })
        }
        composable(Routes.Active, listOf(navArgument("workoutId") { type = NavType.StringType })) { entry ->
            val workoutId = entry.arguments?.getString("workoutId") ?: return@composable
            ActiveRoute(
                repo = repo,
                workoutId = workoutId,
                onBack = { nav.popBackStack() },
                onAdd = { nav.navigate(Routes.picker(workoutId)) },
                onFinished = { nav.resetTo(Routes.Home) },
                onSymptom = { nav.resetTo(Routes.samu(workoutId)) },
            )
        }
        composable(Routes.Samu, listOf(navArgument("workoutId") { type = NavType.StringType })) {
            val context = LocalContext.current
            SamuScreen(
                onCall = {
                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:192")))
                },
                onHome = { nav.resetTo(Routes.Home) },
            )
        }
        composable(Routes.History) {
            HistoryRoute(repo, onOpen = { nav.navigate(Routes.historyDetail(it)) }, onBack = { nav.popBackStack() })
        }
        composable(Routes.HistoryDetail, listOf(navArgument("workoutId") { type = NavType.StringType })) { entry ->
            val workoutId = entry.arguments?.getString("workoutId") ?: return@composable
            HistoryDetailRoute(repo, workoutId, onBack = { nav.popBackStack() })
        }
        composable(Routes.Suggestion) {
            SuggestionRoute(repo, onBack = { nav.popBackStack() })
        }
    }
}

@Composable
private fun HomeRoute(
    repo: MalhouRepository,
    onLog: (String, Boolean) -> Unit,
    onSuggest: () -> Unit,
    onMachines: () -> Unit,
    onHistory: () -> Unit,
    onProfile: () -> Unit,
) {
    val gate by repo.observeGate().collectAsState(initial = null)
    val owned by repo.observeOwned().collectAsState(initial = emptySet())
    val state = gate ?: return
    val scope = rememberCoroutineScope()
    val screening = state.latestScreening
    val profile =
        if (screening == null) {
            TrainingProfile.CONSERVADOR
        } else {
            ScreeningPolicy.resolveProfile(screening.anyYes, state.level)
        }
    val age = state.ageYears ?: ScreeningPolicy.MIN_AGE
    HomeScreen(
        gymName = stringResource(R.string.gym_name),
        goal = state.goal,
        level = state.level,
        profile = profile,
        machineCount = owned.size,
        aiAllowed = ScreeningPolicy.aiAllowed(age),
        onLog = {
            scope.launch {
                val id = repo.startOrResumeWorkout()
                onLog(id, repo.exerciseCount(id) == 0)
            }
        },
        onSuggest = onSuggest,
        onMachines = onMachines,
        onHistory = onHistory,
        onProfile = onProfile,
    )
}

@Composable
private fun PickerRoute(
    repo: MalhouRepository,
    workoutId: String,
    onBack: () -> Unit,
    onAdded: () -> Unit,
) {
    val owned by repo.observeOwned().collectAsState(initial = emptySet())
    val selected = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(setOf<String>()) }
    val scope = rememberCoroutineScope()
    val rows =
        repo.catalog.availableExercises(owned).map { exercise ->
            PickerRow(exercise, repo.catalog.patternsById[exercise.padraoId]?.nome ?: exercise.padraoId)
        }
    PickerScreen(
        rows = rows,
        selected = selected.value,
        onToggle = { id ->
            selected.value = if (id in selected.value) selected.value - id else selected.value + id
        },
        onAdd = {
            scope.launch {
                repo.addExercises(workoutId, selected.value.toList())
                onAdded()
            }
        },
        onBack = onBack,
    )
}

@Composable
private fun ActiveRoute(
    repo: MalhouRepository,
    workoutId: String,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onFinished: () -> Unit,
    onSymptom: () -> Unit,
) {
    val exercises by repo.observeExercises(workoutId).collectAsState(initial = emptyList())
    val sets by repo.observeSets(workoutId).collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    ActiveWorkoutScreen(
        exercises = exercises,
        sets = sets,
        onLog = { exerciseId, reps, load ->
            when (val check = repo.logSet(workoutId, exerciseId, reps, load)) {
                is SetCheck.Invalid -> check.problem
                SetCheck.Valid -> null
            }
        },
        onRemove = { id -> scope.launch { repo.removeExercise(workoutId, id) } },
        onAdd = onAdd,
        onFinish = {
            scope.launch {
                repo.finish(workoutId)
                onFinished()
            }
        },
        onSymptom = {
            scope.launch {
                repo.stopForSymptoms(workoutId)
                onSymptom()
            }
        },
        onBack = onBack,
    )
}

@Composable
private fun HistoryRoute(
    repo: MalhouRepository,
    onOpen: (String) -> Unit,
    onBack: () -> Unit,
) {
    val rows by repo.observeHistory().collectAsState(initial = emptyList())
    val active = stringResource(R.string.status_active)
    val finished = stringResource(R.string.status_finished)
    val stopped = stringResource(R.string.status_stopped)
    HistoryScreen(
        rows =
            rows.map { row ->
                val status = row.status.toWorkoutStatus()
                HistoryRowUi(
                    id = row.id,
                    startedAtEpochMs = row.startedAtEpochMs,
                    status = status,
                    statusLabel =
                        when (status) {
                            WorkoutStatus.ACTIVE -> active
                            WorkoutStatus.FINISHED -> finished
                            WorkoutStatus.STOPPED_SYMPTOMS -> stopped
                        },
                    setCount = row.setCount,
                    exerciseCount = row.exerciseCount,
                )
            },
        onOpen = onOpen,
        onBack = onBack,
    )
}

@Composable
private fun HistoryDetailRoute(
    repo: MalhouRepository,
    workoutId: String,
    onBack: () -> Unit,
) {
    val exercises by repo.observeExercises(workoutId).collectAsState(initial = emptyList())
    val sets by repo.observeSets(workoutId).collectAsState(initial = emptyList())
    HistoryDetailScreen(
        title = stringResource(R.string.history_title),
        exercises = exercises,
        sets = sets,
        onBack = onBack,
    )
}

@Composable
private fun SuggestionRoute(
    repo: MalhouRepository,
    onBack: () -> Unit,
) {
    val gate by repo.observeGate().collectAsState(initial = null)
    val owned by repo.observeOwned().collectAsState(initial = emptySet())
    val state = gate
    val workout =
        if (state?.latestScreening == null || state.ageYears?.let(ScreeningPolicy::aiAllowed) != true) {
            null
        } else {
            val profile = ScreeningPolicy.resolveProfile(state.latestScreening.anyYes, state.level)
            RulesEngine(repo.content).suggest(SuggestionRequest(owned, state.goal, state.level, profile))
        }
    SuggestionScreen(
        workout = workout,
        exerciseNames = repo.catalog.exercisesById.mapValues { it.value.nomePt },
        onBack = onBack,
    )
}

private fun String.toWorkoutStatus(): WorkoutStatus =
    when (this) {
        "finished" -> WorkoutStatus.FINISHED
        "stopped_symptoms" -> WorkoutStatus.STOPPED_SYMPTOMS
        else -> WorkoutStatus.ACTIVE
    }

inline fun <reified T : ViewModel> vmFactory(crossinline create: () -> T): ViewModelProvider.Factory =
    object : ViewModelProvider.Factory {
        override fun <VM : ViewModel> create(modelClass: Class<VM>): VM {
            @Suppress("UNCHECKED_CAST")
            return create() as VM
        }
    }
