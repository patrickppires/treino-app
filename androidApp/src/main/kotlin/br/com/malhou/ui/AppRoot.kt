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
import br.com.malhou.domain.WorkoutStatus
import br.com.malhou.rules.RulesEngine
import br.com.malhou.rules.SuggestionRequest
import br.com.malhou.screening.ScreeningPolicy
import br.com.malhou.ui.home.HomeRecord
import br.com.malhou.ui.home.HomeScreen
import br.com.malhou.ui.profile.LicensesScreen
import br.com.malhou.ui.profile.ProfileScreen
import br.com.malhou.ui.screening.AiPrefsScreen
import br.com.malhou.ui.screening.BirthDateScreen
import br.com.malhou.ui.screening.BlockedScreen
import br.com.malhou.ui.screening.ExtraQuestionsScreen
import br.com.malhou.ui.screening.HealthConsentScreen
import br.com.malhou.ui.screening.ParqFormScreen
import br.com.malhou.ui.screening.ScreeningViewModel
import br.com.malhou.ui.screening.TermoScreen
import br.com.malhou.ui.screening.TermsScreen
import br.com.malhou.ui.selector.ReviewScreen
import br.com.malhou.ui.selector.SelectorScreen
import br.com.malhou.ui.selector.SelectorViewModel
import br.com.malhou.ui.suggestion.SuggestionScreen
import br.com.malhou.ui.workout.ActiveWorkoutActions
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
    var machinePurpose by remember { mutableStateOf(Routes.PURPOSE_EDIT) }

    fun openSamu() {
        nav.navigate(Routes.SamuNow)
    }

    fun continueSuggestion() {
        scope.launch {
            nav.navigate(GateRouter.suggestionRoute(repo.snapshot())) {
                popUpTo(Routes.Home)
            }
        }
    }

    NavHost(navController = nav, startDestination = start) {
        composable(
            Routes.Selector,
            arguments =
                listOf(
                    navArgument("purpose") {
                        type = NavType.StringType
                        defaultValue = Routes.PURPOSE_EDIT
                    },
                ),
        ) { entry ->
            val purpose = entry.arguments?.getString("purpose") ?: Routes.PURPOSE_EDIT
            LaunchedEffect(purpose) { machinePurpose = purpose }
            val state by selectorVm.ui.collectAsState()
            SelectorScreen(
                gymName = gymName,
                state = state,
                onSwipe = selectorVm::decide,
                onUndo = selectorVm::undo,
                onReview = { nav.navigate(Routes.Review) },
                onSamu = ::openSamu,
            )
        }
        composable(Routes.Review) {
            val state by selectorVm.ui.collectAsState()
            ReviewScreen(
                machines = repo.catalog.orderedMachines,
                choices = state?.choices.orEmpty(),
                onToggle = selectorVm::setChoice,
                onSamu = ::openSamu,
                onConfirm = { markRest ->
                    scope.launch {
                        selectorVm.confirm(markRest)
                        if (machinePurpose == Routes.PURPOSE_AI) {
                            continueSuggestion()
                        } else {
                            nav.popBackStack(Routes.Home, inclusive = false)
                        }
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
                onSamu = ::openSamu,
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
        composable(Routes.Terms) {
            TermsScreen(
                onSamu = ::openSamu,
                onAccept = {
                    scope.launch {
                        repo.acceptTerms()
                        nav.resetTo(GateRouter.route(repo.snapshot()))
                    }
                },
            )
        }
        composable(Routes.Health) {
            HealthConsentScreen(
                onBack = { nav.popBackStack() },
                onSamu = ::openSamu,
                onAccept = {
                    scope.launch {
                        repo.acceptHealthConsent()
                        continueSuggestion()
                    }
                },
            )
        }
        composable(Routes.AiPrefs) {
            AiPrefsScreen(
                onBack = { nav.popBackStack() },
                onSamu = ::openSamu,
                onSave = { goal, level, frequency ->
                    scope.launch {
                        repo.saveAiPrefs(goal, level, frequency)
                        continueSuggestion()
                    }
                },
            )
        }
        composable(Routes.Parq) {
            val answers by screeningVm.parq.collectAsState()
            val showSamu by screeningVm.samuPrompt.collectAsState()
            LaunchedEffect(Unit) { screeningVm.prepare() }
            ParqFormScreen(
                answers = answers,
                showSamu = showSamu,
                onAnswer = screeningVm::setParq,
                onDismissSamu = screeningVm::dismissSamuPrompt,
                onContinue = { nav.navigate(Routes.Extras) },
                onBack = { nav.popBackStack() },
                onSamu = ::openSamu,
            )
        }
        composable(Routes.Extras) {
            val answers by screeningVm.extras.collectAsState()
            ExtraQuestionsScreen(
                answers = answers,
                onAnswer = screeningVm::setExtra,
                onContinue = {
                    scope.launch {
                        if (screeningVm.saveIfNoTermo()) {
                            continueSuggestion()
                        } else if (screeningVm.answers() != null) {
                            nav.navigate(Routes.Termo)
                        }
                    }
                },
                onBack = { nav.popBackStack() },
                onSamu = ::openSamu,
            )
        }
        composable(Routes.Termo) {
            val name by screeningVm.name.collectAsState()
            val checked by screeningVm.checked.collectAsState()
            val nameError by screeningVm.nameError.collectAsState()
            LaunchedEffect(Unit) { screeningVm.prepare() }
            TermoScreen(
                name = name,
                checked = checked,
                nameError = nameError,
                onName = screeningVm::updateName,
                onChecked = screeningVm::updateChecked,
                onAccept = {
                    scope.launch {
                        if (screeningVm.acceptTermo()) continueSuggestion()
                    }
                },
                onBack = { nav.popBackStack() },
                onSamu = ::openSamu,
            )
        }
        composable(Routes.Blocked) { BlockedScreen(onSamu = ::openSamu) }
        composable(Routes.Home) {
            HomeRoute(
                repo = repo,
                onOpen = { id, empty ->
                    if (empty) nav.navigate(Routes.picker(id)) else nav.navigate(Routes.active(id))
                },
                onContinue = { id -> nav.navigate(Routes.active(id)) },
                onSuggest = { continueSuggestion() },
                onSamu = ::openSamu,
                onTab = { tab ->
                    when (tab) {
                        "history" -> nav.navigate(Routes.History)
                        "machines" -> nav.navigate(Routes.selector(Routes.PURPOSE_EDIT))
                        "profile" -> nav.navigate(Routes.Profile)
                    }
                },
            )
        }
        composable(Routes.Profile) {
            val current by repo.observeGate().collectAsState(initial = gate)
            val state = current ?: return@composable
            val screening = state.latestScreening
            ProfileScreen(
                birthDateIso = state.birthDateIso,
                goal = state.goal,
                level = state.level,
                profile = screening?.let { ScreeningPolicy.resolveProfile(it.anyYes, state.level) },
                frequencyPerWeek = state.frequencyPerWeek,
                aiPrefsSet = state.aiPrefsSet,
                onGoal = { scope.launch { repo.updateGoalLevel(it, state.level) } },
                onLevel = { scope.launch { repo.updateGoalLevel(state.goal, it) } },
                onBack = { nav.popBackStack() },
                onSamu = ::openSamu,
                onLicenses = { nav.navigate(Routes.Licenses) },
                onTab = { tab ->
                    when (tab) {
                        "home" -> nav.popBackStack(Routes.Home, inclusive = false)
                        "history" -> nav.navigate(Routes.History)
                        "machines" -> nav.navigate(Routes.selector(Routes.PURPOSE_EDIT))
                    }
                },
            )
        }
        composable(Routes.Licenses) {
            LicensesScreen(onBack = { nav.popBackStack() })
        }
        composable(Routes.Picker, listOf(navArgument("workoutId") { type = NavType.StringType })) { entry ->
            val workoutId = entry.arguments?.getString("workoutId") ?: return@composable
            PickerRoute(
                repo,
                workoutId,
                onBack = { nav.popBackStack() },
                onSamu = ::openSamu,
                onAdded = {
                    nav.navigate(Routes.active(workoutId)) {
                        popUpTo(Routes.picker(workoutId)) { inclusive = true }
                    }
                },
            )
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
        composable(Routes.SamuNow) {
            val context = LocalContext.current
            SamuScreen(
                onCall = {
                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:192")))
                },
                onHome = { nav.popBackStack() },
            )
        }
        composable(Routes.History) {
            HistoryRoute(
                repo,
                onOpen = { nav.navigate(Routes.historyDetail(it)) },
                onBack = { nav.popBackStack() },
                onSamu = ::openSamu,
                onTab = { tab ->
                    when (tab) {
                        "home" -> nav.popBackStack(Routes.Home, inclusive = false)
                        "machines" -> nav.navigate(Routes.selector(Routes.PURPOSE_EDIT))
                        "profile" -> nav.navigate(Routes.Profile)
                    }
                },
            )
        }
        composable(Routes.HistoryDetail, listOf(navArgument("workoutId") { type = NavType.StringType })) { entry ->
            val workoutId = entry.arguments?.getString("workoutId") ?: return@composable
            HistoryDetailRoute(repo, workoutId, onBack = { nav.popBackStack() })
        }
        composable(Routes.Suggestion) {
            SuggestionRoute(repo, onBack = { nav.popBackStack() }, onSamu = ::openSamu)
        }
    }
}

@Composable
private fun HomeRoute(
    repo: MalhouRepository,
    onOpen: (String, Boolean) -> Unit,
    onContinue: (String) -> Unit,
    onSuggest: () -> Unit,
    onSamu: () -> Unit,
    onTab: (String) -> Unit,
) {
    val gate by repo.observeGate().collectAsState(initial = null)
    val history by repo.observeHistory().collectAsState(initial = emptyList())
    val state = gate ?: return
    val scope = rememberCoroutineScope()
    val age = state.ageYears ?: ScreeningPolicy.MIN_AGE
    val active = history.firstOrNull { it.status == "active" }
    val last = history.firstOrNull { it.status != "active" }
    val today =
        java.time.LocalDate.now().format(
            java.time.format.DateTimeFormatter.ofPattern(
                "EEEE, d 'de' MMMM",
                java.util.Locale.forLanguageTag("pt-BR"),
            ),
        )
    HomeScreen(
        greeting = state.displayName?.let { "Bora, $it" } ?: "Bora",
        dateLabel = today,
        active = active?.toHome(active = true),
        last = last?.toHome(active = false),
        aiAllowed = ScreeningPolicy.aiAllowed(age),
        onLog = {
            scope.launch {
                val id = repo.startOrResumeWorkout()
                onOpen(id, repo.exerciseCount(id) == 0)
            }
        },
        onContinue = onContinue,
        onSuggest = onSuggest,
        onSamu = onSamu,
        onTab = onTab,
    )
}

private fun br.com.malhou.data.HistoryProjection.toHome(active: Boolean) =
    HomeRecord(
        id = id,
        startedAtEpochMs = startedAtEpochMs,
        setCount = setCount,
        exerciseCount = exerciseCount,
        active = active,
    )

@Composable
private fun PickerRoute(
    repo: MalhouRepository,
    workoutId: String,
    onBack: () -> Unit,
    onSamu: () -> Unit,
    onAdded: () -> Unit,
) {
    val owned by repo.observeOwned().collectAsState(initial = emptySet())
    val scope = rememberCoroutineScope()
    val rows =
        repo.catalog.availableExercises(owned).map { exercise ->
            PickerRow(exercise, repo.catalog.patternsById[exercise.padraoId]?.nome ?: exercise.padraoId)
        }
    PickerScreen(
        rows = rows,
        onPick = { id ->
            scope.launch {
                repo.addExercises(workoutId, listOf(id))
                onAdded()
            }
        },
        onBack = onBack,
        onSamu = onSamu,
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
    val gate by repo.observeGate().collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    ActiveWorkoutScreen(
        exercises = exercises,
        sets = sets,
        showSafetyWarning = gate?.firstLogWarningSeen == false,
        actions =
            ActiveWorkoutActions(
                onLog = { exerciseId, reps, load, kind ->
                    when (val check = repo.logSet(workoutId, exerciseId, reps, load, kind)) {
                        is SetCheck.Invalid -> check.problem
                        SetCheck.Valid -> null
                    }
                },
                onDeleteSet = { id -> scope.launch { repo.deleteSet(workoutId, id) } },
                onSetRest = { id, seconds -> scope.launch { repo.setRest(workoutId, id, seconds) } },
                onLinkNext = { id -> scope.launch { repo.linkWithNext(workoutId, id) } },
                onUnlink = { id -> scope.launch { repo.unlink(workoutId, id) } },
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
                onAcknowledgeSafety = { scope.launch { repo.acknowledgeFirstLogWarning() } },
                onBack = onBack,
            ),
    )
}

@Composable
private fun HistoryRoute(
    repo: MalhouRepository,
    onOpen: (String) -> Unit,
    onBack: () -> Unit,
    onSamu: () -> Unit,
    onTab: (String) -> Unit,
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
        onSamu = onSamu,
        onTab = onTab,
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
    onSamu: () -> Unit,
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
        onSamu = onSamu,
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
