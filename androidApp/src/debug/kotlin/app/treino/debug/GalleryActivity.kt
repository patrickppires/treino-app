package app.treino.debug

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import app.treino.LocaleFix
import app.treino.TreinoApp
import app.treino.domain.Goal
import app.treino.domain.TrainingLevel
import app.treino.domain.TrainingProfile
import app.treino.domain.WorkoutExerciseRef
import app.treino.domain.WorkoutSetLog
import app.treino.domain.WorkoutStatus
import app.treino.rules.RulesEngine
import app.treino.rules.SuggestionRequest
import app.treino.ui.home.HomeScreen
import app.treino.ui.screening.BirthDateScreen
import app.treino.ui.screening.BlockedScreen
import app.treino.ui.screening.ParqScreen
import app.treino.ui.screening.TermoScreen
import app.treino.ui.selector.ReviewScreen
import app.treino.ui.selector.SelectorScreen
import app.treino.ui.selector.SelectorUiState
import app.treino.ui.suggestion.SuggestionScreen
import app.treino.ui.theme.TreinoTheme
import app.treino.ui.workout.ActiveWorkoutScreen
import app.treino.ui.workout.HistoryRowUi
import app.treino.ui.workout.HistoryScreen
import app.treino.ui.workout.PickerRow
import app.treino.ui.workout.PickerScreen
import app.treino.ui.workout.SamuScreen

class GalleryActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleFix.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val screen = intent.getStringExtra("screen") ?: "home"
        val repo = (application as TreinoApp).container.repository
        val machines = repo.catalog.orderedMachines
        val bodyweight = repo.catalog.availableExercises(emptySet())
        setContent {
            TreinoTheme {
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
                    "parq" -> ParqScreen(index = 1, onAnswer = {}, onBack = {})
                    "termo" -> TermoScreen("", false, false, {}, {}, {})
                    "blocked" -> BlockedScreen()
                    "picker" ->
                        PickerScreen(
                            rows =
                                bodyweight.take(6).map { exercise ->
                                    val pattern = repo.catalog.patternsById[exercise.padraoId]?.nome
                                    PickerRow(exercise, pattern ?: exercise.padraoId)
                                },
                            selected = setOf(bodyweight.first().id),
                            onToggle = {},
                            onAdd = {},
                            onBack = {},
                        )
                    "active" ->
                        ActiveWorkoutScreen(
                            exercises =
                                listOf(
                                    WorkoutExerciseRef(
                                        "w",
                                        "flexao_braco_solo",
                                        "Flexão de braço no solo",
                                        1,
                                    ),
                                ),
                            sets =
                                listOf(
                                    WorkoutSetLog(
                                        "s",
                                        "w",
                                        "flexao_braco_solo",
                                        "Flexão de braço no solo",
                                        1,
                                        1,
                                        12,
                                        null,
                                        0L,
                                    ),
                                ),
                            onLog = { _, _, _ -> null },
                            onRemove = {},
                            onAdd = {},
                            onFinish = {},
                            onSymptom = {},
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
                    "samu" -> SamuScreen({}, {})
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
                            gymName = "Minha academia",
                            goal = Goal.SAUDE,
                            level = TrainingLevel.INICIANTE,
                            profile = TrainingProfile.CONSERVADOR,
                            machineCount = 18,
                            aiAllowed = true,
                            onLog = {},
                            onSuggest = {},
                            onMachines = {},
                            onHistory = {},
                            onProfile = {},
                        )
                }
            }
        }
    }
}
