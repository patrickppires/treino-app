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
import br.com.malhou.domain.WorkoutExerciseRef
import br.com.malhou.domain.WorkoutSetLog
import br.com.malhou.domain.WorkoutStatus
import br.com.malhou.rules.RulesEngine
import br.com.malhou.rules.SuggestionRequest
import br.com.malhou.ui.home.HomeScreen
import br.com.malhou.ui.screening.BirthDateScreen
import br.com.malhou.ui.screening.BlockedScreen
import br.com.malhou.ui.screening.ParqFormScreen
import br.com.malhou.ui.screening.TermoScreen
import br.com.malhou.ui.selector.ReviewScreen
import br.com.malhou.ui.selector.SelectorScreen
import br.com.malhou.ui.selector.SelectorUiState
import br.com.malhou.ui.suggestion.SuggestionScreen
import br.com.malhou.ui.theme.MalhouTheme
import br.com.malhou.ui.workout.ActiveWorkoutScreen
import br.com.malhou.ui.workout.HistoryRowUi
import br.com.malhou.ui.workout.HistoryScreen
import br.com.malhou.ui.workout.PickerRow
import br.com.malhou.ui.workout.PickerScreen
import br.com.malhou.ui.workout.SamuScreen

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
                    "birth" -> BirthDateScreen(existingIso = null, errorFuture = false, onConfirm = {}, onSamu = {})
                    "parq" ->
                        ParqFormScreen(
                            answers = listOf(null, null, null, null, null, null, null),
                            showSamu = false,
                            onAnswer = { _, _ -> },
                            onDismissSamu = {},
                            onContinue = {},
                            onBack = {},
                            onSamu = {},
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
                            onSamu = {},
                        )
                    "blocked" -> BlockedScreen(onSamu = {})
                    "picker" ->
                        PickerScreen(
                            rows =
                                bodyweight.take(6).map { exercise ->
                                    val pattern = repo.catalog.patternsById[exercise.padraoId]?.nome
                                    PickerRow(exercise, pattern ?: exercise.padraoId)
                                },
                            onPick = {},
                            onBack = {},
                            onSamu = {},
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
                            showSafetyWarning = false,
                            onAcknowledgeSafety = {},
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
                        SuggestionScreen(workout, repo.catalog.exercisesById.mapValues { it.value.nomePt }, {}, {})
                    }
                    else ->
                        HomeScreen(
                            greeting = "Bora",
                            dateLabel = "quarta, 2 de dezembro",
                            active = null,
                            last = null,
                            aiAllowed = true,
                            onLog = {},
                            onContinue = {},
                            onSuggest = {},
                            onSamu = {},
                            onTab = {},
                        )
                }
            }
        }
    }
}
