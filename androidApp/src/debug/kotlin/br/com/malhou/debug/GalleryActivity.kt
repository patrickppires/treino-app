package br.com.malhou.debug

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import br.com.malhou.LocaleFix
import br.com.malhou.MalhouApp
import br.com.malhou.domain.Goal
import br.com.malhou.domain.TrainingLevel
import br.com.malhou.domain.TrainingProfile
import br.com.malhou.domain.WorkoutStatus
import br.com.malhou.routine.TemplateAudience
import br.com.malhou.rules.RulesEngine
import br.com.malhou.rules.SuggestionRequest
import br.com.malhou.ui.home.HomeActions
import br.com.malhou.ui.home.HomeRecord
import br.com.malhou.ui.home.HomeScreen
import br.com.malhou.ui.routine.RoutineEditActions
import br.com.malhou.ui.routine.RoutineEditScreen
import br.com.malhou.ui.routine.RoutinesActions
import br.com.malhou.ui.routine.RoutinesScreen
import br.com.malhou.ui.routine.TemplatesScreen
import br.com.malhou.ui.screening.BirthDateScreen
import br.com.malhou.ui.screening.BlockedScreen
import br.com.malhou.ui.screening.ParqFormScreen
import br.com.malhou.ui.screening.TermoScreen
import br.com.malhou.ui.selector.ReviewScreen
import br.com.malhou.ui.selector.SelectorScreen
import br.com.malhou.ui.selector.SelectorUiState
import br.com.malhou.ui.suggestion.SuggestionScreen
import br.com.malhou.ui.theme.MalhouTheme
import br.com.malhou.ui.workout.ActiveWorkoutActions
import br.com.malhou.ui.workout.ActiveWorkoutScreen
import br.com.malhou.ui.workout.DoneScreen
import br.com.malhou.ui.workout.DoneUi
import br.com.malhou.ui.workout.HistoryDetailScreen
import br.com.malhou.ui.workout.HistoryRowUi
import br.com.malhou.ui.workout.HistoryScreen
import br.com.malhou.ui.workout.PickerRow
import br.com.malhou.ui.workout.PickerScreen
import br.com.malhou.ui.workout.RestPreview

class GalleryActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleFix.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val screen = intent.getStringExtra("screen") ?: "home"
        val repo = (application as MalhouApp).container.repository
        val machines = repo.catalog.orderedMachines
        val bodyweight = repo.catalog.availableExercises(emptySet())
        setContent {
            MalhouTheme {
                when (screen) {
                    "selector" ->
                        SelectorScreen(
                            gymName = "Minha academia",
                            state =
                                SelectorUiState(
                                    pending = listOf(machines.first()),
                                    choices = emptyMap(),
                                    decided = 12,
                                    total = machines.size,
                                    canUndo = true,
                                ),
                            onSwipe = { _, _ -> },
                            onUndo = {},
                            onReview = {},
                        )
                    "review" ->
                        ReviewScreen(
                            machines = machines.take(8),
                            choices =
                                machines.take(6).mapIndexed {
                                        index,
                                        machine,
                                    ->
                                    machine.id to (index % 2 == 0)
                                }.toMap(),
                            onToggle = { _, _ -> },
                            onConfirm = {},
                            onBack = {},
                        )
                    "birth" -> BirthDateScreen(existingIso = null, errorFuture = false, onConfirm = {})
                    "parq" ->
                        ParqFormScreen(
                            answers = listOf(null, null, null, null, null, null, null),
                            onAnswer = { _, _ -> },
                            onContinue = {},
                            onBack = {},
                        )
                    "termo" ->
                        TermoScreen(
                            name = "Ana Maria",
                            checked = false,
                            nameError = false,
                            onName = {},
                            onChecked = {},
                            onAccept = {},
                            onBack = {},
                        )
                    "blocked" -> BlockedScreen()
                    "picker" ->
                        PickerScreen(
                            rows =
                                bodyweight.take(6).map { exercise ->
                                    val pattern = repo.catalog.patternsById[exercise.padraoId]?.nome
                                    PickerRow(exercise, pattern ?: exercise.padraoId)
                                },
                            onPick = {},
                            onBack = {},
                        )
                    "active", "active_rest", "active_rest_bar" ->
                        ActiveWorkoutScreen(
                            exercises = GallerySamples.exercises,
                            sets = GallerySamples.sets,
                            showSafetyWarning = false,
                            actions = ActiveWorkoutActions(onLog = { _, _, _, _ -> null }),
                            title = "B · Costas e bíceps",
                            startedAtEpochMs = System.currentTimeMillis() - 24 * 60_000L,
                            previous = GallerySamples.previous,
                            initialRest =
                                if (screen == "active") {
                                    null
                                } else {
                                    RestPreview(
                                        endsAt = System.currentTimeMillis() + 76_000,
                                        totalSeconds = 120,
                                        nextExerciseId = "puxada",
                                        minimized = screen == "active_rest_bar",
                                    )
                                },
                        )
                    "routines" ->
                        RoutinesScreen(
                            routines = GallerySamples.routines,
                            todayId = "b",
                            actions = RoutinesActions(),
                        )
                    "templates" ->
                        TemplatesScreen(
                            initialLevel = TrainingLevel.INTERMEDIARIO,
                            initialDays = 4,
                            hasRoutines = true,
                            exerciseNames = repo.catalog.exercisesById.mapValues { it.value.nomePt },
                            onApply = { _, _ -> },
                            onBack = {},
                            initialAudience = TemplateAudience.FEMALE,
                        )
                    "routine_edit" ->
                        RoutineEditScreen(
                            letter = "B",
                            name = "Costas e bíceps",
                            exercises = GallerySamples.routineExercises,
                            actions = RoutineEditActions(),
                        )
                    "done" ->
                        DoneScreen(
                            done =
                                DoneUi(
                                    routineLabel = "B · Costas e bíceps",
                                    dateLabel = "7 dez",
                                    minutes = 52,
                                    volumeKg = 6100.0,
                                    setCount = 20,
                                    exerciseCount = 6,
                                    gymName = "Academia do bairro",
                                    nextLabel = "Próximo treino: Ficha C · Pernas",
                                ),
                            onHome = {},
                        )
                    "home_empty" ->
                        HomeScreen(
                            greeting = "Bora, Patrick",
                            dateLabel = "segunda, 7 de dezembro",
                            gymName = "Minha academia",
                            active = null,
                            today = null,
                            sequence = emptyList(),
                            last = null,
                            aiAllowed = true,
                            actions = HomeActions(),
                        )
                    "history_detail" ->
                        HistoryDetailScreen(
                            title = "Treino de 2 de dezembro",
                            exercises = GallerySamples.exercises,
                            sets = GallerySamples.sets,
                            onBack = {},
                        )
                    "history" ->
                        HistoryScreen(
                            rows =
                                listOf(
                                    HistoryRowUi("w", 1_764_700_000_000, WorkoutStatus.FINISHED, "Concluído", 8, 4),
                                ),
                            onOpen = {},
                            onBack = {},
                        )
                    "suggestion" -> {
                        val owned = machines.map { it.id }.toSet()
                        val workout =
                            RulesEngine(repo.content).suggest(
                                SuggestionRequest(
                                    owned,
                                    Goal.HIPERTROFIA,
                                    TrainingLevel.INICIANTE,
                                    TrainingProfile.CONSERVADOR,
                                ),
                            )
                        SuggestionScreen(workout, repo.catalog.exercisesById.mapValues { it.value.nomePt }, {})
                    }
                    else ->
                        HomeScreen(
                            greeting = "Bora, Patrick",
                            dateLabel = "segunda, 7 de dezembro",
                            gymName = "Academia do bairro",
                            active = null,
                            today = GallerySamples.routines[1],
                            sequence = GallerySamples.routines.drop(1) + GallerySamples.routines.first(),
                            last = HomeRecord("w", 1_764_700_000_000, 18, 5, false, "A · Peito e tríceps"),
                            aiAllowed = true,
                            actions = HomeActions(),
                        )
                }
            }
        }
    }
}
