package br.com.malhou.ui.workout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.malhou.R
import br.com.malhou.domain.Exercise
import br.com.malhou.domain.WorkoutExerciseRef
import br.com.malhou.domain.WorkoutSetLog
import br.com.malhou.domain.WorkoutStatus
import br.com.malhou.ui.components.MalhouBottomBar
import br.com.malhou.ui.components.MalhouTopBar
import br.com.malhou.ui.components.SamuButton
import br.com.malhou.ui.foldPt
import br.com.malhou.ui.formatEpoch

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
    val labels = groupLabels(exercises.sortedBy { it.orderIndex })
    Scaffold(topBar = { MalhouTopBar(title, onBack = onBack) }) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(exercises, key = { it.exerciseId }) { exercise ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val label = labels[exercise.exerciseId]
                    Text(
                        if (label == null) exercise.exerciseName else "$label · ${exercise.exerciseName}",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    val logged = sets.filter { it.exerciseId == exercise.exerciseId }
                    if (logged.isEmpty()) Text("—")
                    logged.forEach { SetLine(it) }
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
