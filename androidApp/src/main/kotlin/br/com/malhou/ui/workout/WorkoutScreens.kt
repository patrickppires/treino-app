package br.com.malhou.ui.workout

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import br.com.malhou.R
import br.com.malhou.domain.Exercise
import br.com.malhou.domain.WorkoutExerciseRef
import br.com.malhou.domain.WorkoutSetLog
import br.com.malhou.domain.WorkoutStatus
import br.com.malhou.ui.LoadParse
import br.com.malhou.ui.components.MalhouBottomBar
import br.com.malhou.ui.components.MalhouTopBar
import br.com.malhou.ui.components.PrimaryButtonHeight
import br.com.malhou.ui.components.RestTimer
import br.com.malhou.ui.components.SamuButton
import br.com.malhou.ui.foldPt
import br.com.malhou.ui.formatEpoch
import br.com.malhou.ui.formatKg
import br.com.malhou.ui.parseLoad
import br.com.malhou.workout.SetProblem
import kotlinx.coroutines.launch

data class PickerRow(val exercise: Exercise, val patternName: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickerScreen(
    rows: List<PickerRow>,
    onPick: (String) -> Unit,
    onBack: () -> Unit,
    onSamu: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val folded = query.foldPt()
    val visible =
        rows.filter { row ->
            folded.isBlank() || row.exercise.nomePt.foldPt().contains(folded) ||
                row.exercise.sinonimos.any { it.foldPt().contains(folded) }
        }
    Scaffold(
        topBar = {
            MalhouTopBar(stringResource(R.string.picker_title), onBack = onBack, onSamu = onSamu)
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.picker_search)) },
                    singleLine = true,
                )
            }
            if (visible.isEmpty()) {
                item { Text(stringResource(R.string.picker_empty)) }
            }
            items(visible, key = { it.exercise.id }) { row ->
                Card(onClick = { onPick(row.exercise.id) }) {
                    Column(Modifier.padding(16.dp)) {
                        Text(row.exercise.nomePt, style = MaterialTheme.typography.titleMedium)
                        Text(
                            row.patternName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(row.exercise.resumoExecucao, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveWorkoutScreen(
    exercises: List<WorkoutExerciseRef>,
    sets: List<WorkoutSetLog>,
    onLog: suspend (exerciseId: String, reps: Int, load: Double?) -> SetProblem?,
    onRemove: (String) -> Unit,
    onAdd: () -> Unit,
    onFinish: () -> Unit,
    onSymptom: () -> Unit,
    showSafetyWarning: Boolean,
    onAcknowledgeSafety: () -> Unit,
    onBack: () -> Unit,
) {
    val reps = remember { mutableStateMapOf<String, String>() }
    val loads = remember { mutableStateMapOf<String, String>() }
    var error by remember { mutableStateOf<Pair<String, SetProblem>?>(null) }
    var restLeft by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    LaunchedEffect(restLeft) {
        if (restLeft <= 0) return@LaunchedEffect
        kotlinx.coroutines.delay(1000)
        restLeft -= 1
    }
    if (showSafetyWarning) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.safety_title)) },
            text = { Text(stringResource(R.string.safety_body)) },
            confirmButton = {
                Button(onClick = onAcknowledgeSafety) { Text(stringResource(R.string.safety_ack)) }
            },
            dismissButton = {
                OutlinedButton(onClick = {
                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:192")))
                }) { Text(stringResource(R.string.samu_call)) }
            },
        )
    }
    Scaffold(
        topBar = {
            MalhouTopBar(stringResource(R.string.active_title), onBack = onBack, onSamu = onSymptom)
        },
        bottomBar = {
            Column(
                Modifier.navigationBarsPadding().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(onClick = onFinish, modifier = Modifier.fillMaxWidth().height(PrimaryButtonHeight)) {
                    Text(stringResource(R.string.finish_workout))
                }
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (restLeft > 0) {
                item {
                    RestTimer(
                        secondsLeft = restLeft,
                        onAdjust = { delta -> restLeft = (restLeft + delta).coerceAtLeast(0) },
                        onSkip = { restLeft = 0 },
                    )
                }
            }
            item {
                TextButton(onClick = onAdd) { Text(stringResource(R.string.add_exercise)) }
            }
            if (exercises.isEmpty()) {
                item { Text(stringResource(R.string.active_empty)) }
            }
            items(exercises, key = { it.exerciseId }) { exercise ->
                val logged = sets.filter { it.exerciseId == exercise.exerciseId }
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(exercise.exerciseName, style = MaterialTheme.typography.titleMedium)
                        logged.forEach { set ->
                            val load = set.loadKg
                            val line =
                                if (load == null) {
                                    stringResource(R.string.set_reps, set.setNumber, set.reps)
                                } else {
                                    stringResource(R.string.set_reps_load, set.setNumber, set.reps, formatKg(load))
                                }
                            Text(line)
                        }
                        val last = logged.lastOrNull()
                        val repsText = reps[exercise.exerciseId] ?: last?.reps?.toString().orEmpty()
                        val loadText = loads[exercise.exerciseId] ?: last?.loadKg?.let { formatKg(it) }.orEmpty()
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = repsText,
                                onValueChange = { reps[exercise.exerciseId] = it.filter { ch -> ch.isDigit() } },
                                modifier = Modifier.weight(1f),
                                label = { Text(stringResource(R.string.reps)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                            )
                            OutlinedTextField(
                                value = loadText,
                                onValueChange = { loads[exercise.exerciseId] = it },
                                modifier = Modifier.weight(1f),
                                label = { Text(stringResource(R.string.load)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                            )
                        }
                        if (error?.first == exercise.exerciseId) {
                            Text(errorMessage(error?.second), color = MaterialTheme.colorScheme.error)
                        }
                        Row {
                            TextButton(onClick = {
                                val parsedReps = repsText.toIntOrNull()
                                if (parsedReps == null) {
                                    error = exercise.exerciseId to SetProblem.REPS
                                    return@TextButton
                                }
                                val parsedLoad =
                                    when (val parsed = parseLoad(loadText)) {
                                        LoadParse.Invalid -> {
                                            error = exercise.exerciseId to SetProblem.LOAD
                                            return@TextButton
                                        }
                                        is LoadParse.Ok -> parsed.kg
                                    }
                                scope.launch {
                                    val problem = onLog(exercise.exerciseId, parsedReps, parsedLoad)
                                    error = problem?.let { exercise.exerciseId to it }
                                    if (problem == null) restLeft = 90
                                }
                            }) { Text(stringResource(R.string.save_set)) }
                            if (logged.isEmpty()) {
                                TextButton(onClick = { onRemove(exercise.exerciseId) }) {
                                    Text(stringResource(R.string.remove_exercise))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun errorMessage(problem: SetProblem?): String =
    when (problem) {
        SetProblem.REPS -> stringResource(R.string.reps_error)
        SetProblem.LOAD -> stringResource(R.string.load_error)
        SetProblem.CLOSED -> stringResource(R.string.closed_error)
        null -> ""
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    rows: List<HistoryRowUi>,
    onOpen: (String) -> Unit,
    onBack: () -> Unit,
    onSamu: (() -> Unit)? = null,
    onTab: ((String) -> Unit)? = null,
) {
    Scaffold(
        topBar = { MalhouTopBar(stringResource(R.string.history_title), onBack = onBack, onSamu = onSamu) },
        bottomBar = { if (onTab != null) MalhouBottomBar("history", onTab) },
    ) { padding ->
        if (rows.isEmpty()) {
            Text(stringResource(R.string.history_empty), modifier = Modifier.padding(padding).padding(20.dp))
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(rows, key = { it.id }) { row ->
                    Card(onClick = { onOpen(row.id) }) {
                        Column(Modifier.padding(16.dp)) {
                            Text(formatEpoch(row.startedAtEpochMs), style = MaterialTheme.typography.titleMedium)
                            Text(row.statusLabel)
                            Text(stringResource(R.string.history_sets, row.setCount, row.exerciseCount))
                        }
                    }
                }
            }
        }
    }
}

data class HistoryRowUi(
    val id: String,
    val startedAtEpochMs: Long,
    val status: WorkoutStatus,
    val statusLabel: String,
    val setCount: Int,
    val exerciseCount: Int,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryDetailScreen(
    title: String,
    exercises: List<WorkoutExerciseRef>,
    sets: List<WorkoutSetLog>,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title) },
                navigationIcon = { TextButton(onClick = onBack) { Text(stringResource(R.string.back)) } },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(exercises, key = { it.exerciseId }) { exercise ->
                Column {
                    Text(exercise.exerciseName, style = MaterialTheme.typography.titleMedium)
                    val logged = sets.filter { it.exerciseId == exercise.exerciseId }
                    if (logged.isEmpty()) {
                        Text("—")
                    }
                    logged.forEach { set ->
                        val load = set.loadKg
                        val line =
                            if (load == null) {
                                stringResource(R.string.set_reps, set.setNumber, set.reps)
                            } else {
                                stringResource(R.string.set_reps_load, set.setNumber, set.reps, formatKg(load))
                            }
                        Text(line)
                    }
                }
            }
        }
    }
}

@Composable
fun SamuScreen(
    onCall: () -> Unit,
    onHome: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.samu_title), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.samu_body), style = MaterialTheme.typography.bodyLarge)
        SamuButton(onClick = onCall, large = true, modifier = Modifier.fillMaxWidth())
        OutlinedButton(onClick = onHome, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.samu_home))
        }
    }
}
