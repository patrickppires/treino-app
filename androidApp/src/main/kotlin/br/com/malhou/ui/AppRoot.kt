package br.com.malhou.ui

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
import br.com.malhou.routine.Routine
import br.com.malhou.routine.RoutineRotation
import br.com.malhou.rules.RulesEngine
import br.com.malhou.rules.SuggestionRequest
import br.com.malhou.screening.ScreeningPolicy
import br.com.malhou.ui.home.HomeActions
import br.com.malhou.ui.home.HomeRecord
import br.com.malhou.ui.home.HomeRoutine
import br.com.malhou.ui.home.HomeScreen
import br.com.malhou.ui.profile.LicensesScreen
import br.com.malhou.ui.profile.ProfileScreen
import br.com.malhou.ui.routine.GymDialog
import br.com.malhou.ui.routine.RoutineEditActions
import br.com.malhou.ui.routine.RoutineEditScreen
import br.com.malhou.ui.routine.RoutinesActions
import br.com.malhou.ui.routine.RoutinesScreen
import br.com.malhou.ui.routine.TemplatesScreen
import br.com.malhou.ui.routine.lettersFor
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
import br.com.malhou.ui.workout.DoneScreen
import br.com.malhou.ui.workout.DoneUi
import br.com.malhou.ui.workout.HistoryDetailScreen
import br.com.malhou.ui.workout.HistoryRowUi
import br.com.malhou.ui.workout.HistoryScreen
import br.com.malhou.ui.workout.PickerRow
import br.com.malhou.ui.workout.PickerScreen
import br.com.malhou.workout.SetCheck
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
            LaunchedEffect(Unit) { screeningVm.prepare() }
            ParqFormScreen(
                answers = answers,
                onAnswer = screeningVm::setParq,
                onContinue = { nav.navigate(Routes.Extras) },
                onBack = { nav.popBackStack() },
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
            )
        }
        composable(Routes.Blocked) { BlockedScreen() }
        composable(Routes.Home) {
            HomeRoute(
                repo = repo,
                onOpen = { id, empty ->
                    if (empty) nav.navigate(Routes.picker(id)) else nav.navigate(Routes.active(id))
                },
                onSuggest = { continueSuggestion() },
                onRoutines = { nav.navigate(Routes.Routines) },
                onMachines = { nav.navigate(Routes.selector(Routes.PURPOSE_EDIT)) },
                onHistory = { nav.navigate(Routes.History) },
                onProfile = { nav.navigate(Routes.Profile) },
            )
        }
        composable(Routes.Routines) {
            RoutinesRoute(
                repo = repo,
                onOpen = { nav.navigate(Routes.routineEdit(it)) },
                onStarted = { nav.navigate(Routes.active(it)) { popUpTo(Routes.Home) } },
                onTemplates = { nav.navigate(Routes.Templates) },
                onBack = { nav.popBackStack() },
                onTab = { tab ->
                    when (tab) {
                        "home" -> nav.popBackStack(Routes.Home, inclusive = false)
                        "routines" -> nav.navigate(Routes.Routines) { popUpTo(Routes.Home) }
                        "history" -> nav.navigate(Routes.History) { popUpTo(Routes.Home) }
                        "profile" -> nav.navigate(Routes.Profile) { popUpTo(Routes.Home) }
                    }
                },
            )
        }
        composable(Routes.Templates) {
            val current by repo.observeGate().collectAsState(initial = gate)
            val routines by repo.observeRoutines().collectAsState(initial = emptyList())
            TemplatesScreen(
                initialLevel = current?.level ?: br.com.malhou.domain.TrainingLevel.INICIANTE,
                initialDays = current?.frequencyPerWeek ?: 3,
                hasRoutines = routines.isNotEmpty(),
                exerciseNames = repo.catalog.exercisesById.mapValues { it.value.nomePt },
                onApply = { template, replace ->
                    scope.launch {
                        repo.applyTemplate(template, replace)
                        onMain { nav.popBackStack() }
                    }
                },
                onBack = { nav.popBackStack() },
            )
        }
        composable(Routes.RoutineEdit, listOf(navArgument("routineId") { type = NavType.StringType })) { entry ->
            val routineId = entry.arguments?.getString("routineId") ?: return@composable
            RoutineEditRoute(
                repo = repo,
                routineId = routineId,
                onAdd = { nav.navigate(Routes.routinePicker(routineId)) },
                onStarted = { nav.navigate(Routes.active(it)) { popUpTo(Routes.Home) } },
                onBack = { nav.popBackStack() },
            )
        }
        composable(Routes.RoutinePicker, listOf(navArgument("routineId") { type = NavType.StringType })) { entry ->
            val routineId = entry.arguments?.getString("routineId") ?: return@composable
            val owned by repo.observeOwned().collectAsState(initial = emptySet())
            val rows =
                repo.catalog.availableExercises(owned).map { exercise ->
                    PickerRow(exercise, repo.catalog.patternsById[exercise.padraoId]?.nome ?: exercise.padraoId)
                }
            PickerScreen(
                rows = rows,
                onPick = { id ->
                    scope.launch {
                        repo.addRoutineExercises(routineId, listOf(id))
                        onMain { nav.popBackStack() }
                    }
                },
                onBack = { nav.popBackStack() },
            )
        }
        composable(Routes.Done, listOf(navArgument("workoutId") { type = NavType.StringType })) { entry ->
            val workoutId = entry.arguments?.getString("workoutId") ?: return@composable
            DoneRoute(repo, workoutId, onHome = { nav.popBackStack(Routes.Home, inclusive = false) })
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
                onLicenses = { nav.navigate(Routes.Licenses) },
                onMachines = { nav.navigate(Routes.selector(Routes.PURPOSE_EDIT)) },
                onTab = { tab ->
                    when (tab) {
                        "home" -> nav.popBackStack(Routes.Home, inclusive = false)
                        "routines" -> nav.navigate(Routes.Routines) { popUpTo(Routes.Home) }
                        "history" -> nav.navigate(Routes.History) { popUpTo(Routes.Home) }
                        "profile" -> nav.navigate(Routes.Profile) { popUpTo(Routes.Home) }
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
                onFinished = {
                    nav.navigate(Routes.done(workoutId)) { popUpTo(Routes.Home) }
                },
            )
        }
        composable(Routes.History) {
            HistoryRoute(
                repo,
                onOpen = { nav.navigate(Routes.historyDetail(it)) },
                onBack = { nav.popBackStack() },
                onTab = { tab ->
                    when (tab) {
                        "home" -> nav.popBackStack(Routes.Home, inclusive = false)
                        "routines" -> nav.navigate(Routes.Routines) { popUpTo(Routes.Home) }
                        "history" -> nav.navigate(Routes.History) { popUpTo(Routes.Home) }
                        "profile" -> nav.navigate(Routes.Profile) { popUpTo(Routes.Home) }
                    }
                },
            )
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
    onOpen: (String, Boolean) -> Unit,
    onSuggest: () -> Unit,
    onRoutines: () -> Unit,
    onMachines: () -> Unit,
    onHistory: () -> Unit,
    onProfile: () -> Unit,
) {
    val gate by repo.observeGate().collectAsState(initial = null)
    val history by repo.observeHistory().collectAsState(initial = emptyList())
    val routines by repo.observeRoutines().collectAsState(initial = emptyList())
    val todayRoutine by repo.observeTodayRoutine().collectAsState(initial = null)
    val gymName by repo.observeGymName().collectAsState(initial = null)
    val state = gate ?: return
    val scope = rememberCoroutineScope()
    var editingGym by remember { mutableStateOf(false) }
    val age = state.ageYears ?: ScreeningPolicy.MIN_AGE
    val active = history.firstOrNull { it.status == "active" }
    val last = history.firstOrNull { it.status != "active" }
    val letters = lettersFor(routines.map { it.id })
    val homeRoutines = routines.map { HomeRoutine(it.id, letters.getValue(it.id), it.name, it.exerciseCount) }
    val today = homeRoutines.firstOrNull { it.id == todayRoutine?.id }
    val sequence =
        RoutineRotation.upcoming(
            routines.map {
                Routine(it.id, it.name, it.position)
            },
            todayRoutine?.let { Routine(it.id, it.name, it.position) },
        )
            .mapNotNull { r -> homeRoutines.firstOrNull { it.id == r.id } }
    val dateLabel =
        java.time.LocalDate.now().format(
            java.time.format.DateTimeFormatter.ofPattern(
                "EEEE, d 'de' MMMM",
                java.util.Locale.forLanguageTag("pt-BR"),
            ),
        )
    val defaultGym = stringResource(R.string.gym_name)
    if (editingGym) {
        GymDialog(
            name = gymName.orEmpty().takeIf { it != defaultGym }.orEmpty(),
            onDismiss = { editingGym = false },
            onSave = {
                editingGym = false
                scope.launch { repo.renameGym(it) }
            },
            onMachines = {
                editingGym = false
                onMachines()
            },
        )
    }
    HomeScreen(
        greeting = state.displayName?.let { "Bora, $it" } ?: "Bora",
        dateLabel = dateLabel,
        gymName = gymName ?: defaultGym,
        active = active?.toHome(active = true),
        today = today,
        sequence = sequence,
        last = last?.toHome(active = false),
        aiAllowed = ScreeningPolicy.aiAllowed(age),
        actions =
            HomeActions(
                onStartRoutine = { id ->
                    scope.launch {
                        val workoutId = repo.startRoutine(id)
                        val empty = repo.exerciseCount(workoutId) == 0
                        onMain { onOpen(workoutId, empty) }
                    }
                },
                onFreeWorkout = {
                    scope.launch {
                        val id = repo.startOrResumeWorkout()
                        val empty = repo.exerciseCount(id) == 0
                        onMain { onOpen(id, empty) }
                    }
                },
                onContinue = { onOpen(it, false) },
                onRoutines = onRoutines,
                onGym = { editingGym = true },
                onHistory = onHistory,
                onProfile = onProfile,
                onSuggest = onSuggest,
                onMachines = onMachines,
            ),
    )
}

private fun br.com.malhou.data.HistoryProjection.toHome(active: Boolean) =
    HomeRecord(
        id = id,
        startedAtEpochMs = startedAtEpochMs,
        setCount = setCount,
        exerciseCount = exerciseCount,
        active = active,
        routineName = routineName,
    )

@Composable
private fun RoutinesRoute(
    repo: MalhouRepository,
    onOpen: (String) -> Unit,
    onStarted: (String) -> Unit,
    onTemplates: () -> Unit,
    onBack: () -> Unit,
    onTab: (String) -> Unit,
) {
    val routines by repo.observeRoutines().collectAsState(initial = emptyList())
    val today by repo.observeTodayRoutine().collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    val letters = lettersFor(routines.map { it.id })
    RoutinesScreen(
        routines = routines.map { HomeRoutine(it.id, letters.getValue(it.id), it.name, it.exerciseCount) },
        todayId = today?.id,
        actions =
            RoutinesActions(
                onOpen = onOpen,
                onTrain = { id ->
                    scope.launch {
                        val workoutId = repo.startRoutine(id)
                        onMain { onStarted(workoutId) }
                    }
                },
                onMove = { id, delta -> scope.launch { repo.moveRoutine(id, delta) } },
                onCreate = { name ->
                    scope.launch {
                        val id = repo.createRoutine(name)
                        onMain { onOpen(id) }
                    }
                },
                onTemplates = onTemplates,
                onBack = onBack,
                onTab = onTab,
            ),
    )
}

@Composable
private fun RoutineEditRoute(
    repo: MalhouRepository,
    routineId: String,
    onAdd: () -> Unit,
    onStarted: (String) -> Unit,
    onBack: () -> Unit,
) {
    val routines by repo.observeRoutines().collectAsState(initial = emptyList())
    val exercises by repo.observeRoutineExercises(routineId).collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val routine = routines.firstOrNull { it.id == routineId } ?: return
    val letter = lettersFor(routines.map { it.id }).getValue(routineId)
    RoutineEditScreen(
        letter = letter,
        name = routine.name,
        exercises = exercises,
        actions =
            RoutineEditActions(
                onUpdate = { scope.launch { repo.updateRoutineExercise(it) } },
                onRemove = { scope.launch { repo.removeRoutineExercise(routineId, it) } },
                onLinkNext = { scope.launch { repo.linkRoutineWithNext(routineId, it) } },
                onUnlink = { scope.launch { repo.unlinkRoutine(routineId, it) } },
                onAdd = onAdd,
                onRename = { scope.launch { repo.renameRoutine(routineId, it) } },
                onDelete = {
                    scope.launch {
                        repo.deleteRoutine(routineId)
                        onMain(onBack)
                    }
                },
                onTrain = {
                    scope.launch {
                        val workoutId = repo.startRoutine(routineId)
                        onMain { onStarted(workoutId) }
                    }
                },
                onBack = onBack,
            ),
    )
}

@Composable
private fun DoneRoute(
    repo: MalhouRepository,
    workoutId: String,
    onHome: () -> Unit,
) {
    val routines by repo.observeRoutines().collectAsState(initial = emptyList())
    val next by repo.observeTodayRoutine().collectAsState(initial = null)
    val gymName by repo.observeGymName().collectAsState(initial = null)
    var summary by remember { mutableStateOf<br.com.malhou.data.WorkoutSummary?>(null) }
    LaunchedEffect(workoutId) { summary = repo.workoutSummary(workoutId) }
    val s = summary ?: return
    val letters = lettersFor(routines.map { it.id })
    val routineLetter = routines.firstOrNull { it.name == s.routineName }?.let { letters[it.id] }
    DoneScreen(
        done =
            DoneUi(
                routineLabel = s.routineName?.let { name -> routineLetter?.let { "$it · $name" } ?: name },
                dateLabel =
                    java.time.Instant.ofEpochMilli(
                        s.startedAtEpochMs,
                    ).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                        .format(
                            java.time.format.DateTimeFormatter.ofPattern(
                                "d MMM",
                                java.util.Locale.forLanguageTag("pt-BR"),
                            ),
                        ),
                minutes = s.minutes,
                volumeKg = s.volumeKg,
                setCount = s.setCount,
                exerciseCount = s.exerciseCount,
                gymName = gymName ?: stringResource(R.string.gym_name),
                nextLabel = next?.let { stringResource(R.string.done_next, letters[it.id] ?: "", it.name) },
            ),
        onHome = onHome,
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
    )
}

@Composable
private fun ActiveRoute(
    repo: MalhouRepository,
    workoutId: String,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onFinished: () -> Unit,
) {
    val exercises by repo.observeExercises(workoutId).collectAsState(initial = emptyList())
    val sets by repo.observeSets(workoutId).collectAsState(initial = emptyList())
    val gate by repo.observeGate().collectAsState(initial = null)
    val scope = rememberCoroutineScope()
    var info by remember { mutableStateOf<br.com.malhou.data.WorkoutSummary?>(null) }
    var previous by remember { mutableStateOf<Map<String, List<br.com.malhou.routine.PreviousSet>>>(emptyMap()) }
    LaunchedEffect(workoutId) { info = repo.workoutSummary(workoutId) }
    val ids = exercises.map { it.exerciseId }
    LaunchedEffect(ids) { previous = repo.lastTime(workoutId, ids) }
    ActiveWorkoutScreen(
        exercises = exercises,
        sets = sets,
        title = info?.routineName,
        startedAtEpochMs = info?.startedAtEpochMs,
        previous = previous,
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
                        onMain(onFinished)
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

/** Room can resume on its own thread; navigation must run on the main thread. */
private suspend fun onMain(block: () -> Unit) = withContext(Dispatchers.Main.immediate) { block() }

inline fun <reified T : ViewModel> vmFactory(crossinline create: () -> T): ViewModelProvider.Factory =
    object : ViewModelProvider.Factory {
        override fun <VM : ViewModel> create(modelClass: Class<VM>): VM {
            @Suppress("UNCHECKED_CAST")
            return create() as VM
        }
    }
