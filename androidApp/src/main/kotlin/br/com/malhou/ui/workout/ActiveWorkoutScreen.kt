package br.com.malhou.ui.workout

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.malhou.R
import br.com.malhou.domain.SetKind
import br.com.malhou.domain.WorkoutExerciseRef
import br.com.malhou.domain.WorkoutSetLog
import br.com.malhou.ui.LoadParse
import br.com.malhou.ui.components.MalhouTopBar
import br.com.malhou.ui.components.PrimaryButtonHeight
import br.com.malhou.ui.formatKg
import br.com.malhou.ui.parseLoad
import br.com.malhou.workout.SetPlanning
import br.com.malhou.workout.SetProblem
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Everything the active workout screen can ask the app to do. */
class ActiveWorkoutActions(
    val onLog: suspend (exerciseId: String, reps: Int, load: Double?, kind: SetKind) -> SetProblem?,
    val onDeleteSet: (setId: String) -> Unit = {},
    val onSetRest: (exerciseId: String, seconds: Int) -> Unit = { _, _ -> },
    val onLinkNext: (exerciseId: String) -> Unit = {},
    val onUnlink: (exerciseId: String) -> Unit = {},
    val onRemove: (exerciseId: String) -> Unit = {},
    val onAdd: () -> Unit = {},
    val onFinish: () -> Unit = {},
    val onSymptom: () -> Unit = {},
    val onAcknowledgeSafety: () -> Unit = {},
    val onBack: () -> Unit = {},
)

@Composable
fun ActiveWorkoutScreen(
    exercises: List<WorkoutExerciseRef>,
    sets: List<WorkoutSetLog>,
    showSafetyWarning: Boolean,
    actions: ActiveWorkoutActions,
    initialRestEndsAt: Long = 0L,
    now: () -> Long = System::currentTimeMillis,
) {
    val reps = remember { mutableStateMapOf<String, String>() }
    val loads = remember { mutableStateMapOf<String, String>() }
    val kinds = remember { mutableStateMapOf<String, SetKind>() }
    var error by remember { mutableStateOf<Pair<String, SetProblem>?>(null) }
    // Hora em que o descanso acaba: sobrevive a rotação e não atrasa se a tela travar.
    var restEndsAt by rememberSaveable { mutableLongStateOf(initialRestEndsAt) }
    var restNext by rememberSaveable { mutableStateOf<String?>(null) }
    var restLeft by remember { mutableIntStateOf(0) }
    var restDialogFor by remember { mutableStateOf<WorkoutExerciseRef?>(null) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val ordered = exercises.sortedBy { it.orderIndex }
    val groupLabels = groupLabels(ordered)

    LaunchedEffect(restEndsAt) {
        while (true) {
            val left = ((restEndsAt - now()) / 1000.0).let { kotlin.math.ceil(it).toInt() }.coerceAtLeast(0)
            if (restLeft > 0 && left == 0) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            restLeft = left
            if (left == 0) break
            delay(250)
        }
    }

    if (showSafetyWarning) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text(stringResource(R.string.safety_title)) },
            text = { Text(stringResource(R.string.safety_body)) },
            confirmButton = {
                Button(onClick = actions.onAcknowledgeSafety) { Text(stringResource(R.string.safety_ack)) }
            },
            dismissButton = {
                OutlinedButton(onClick = {
                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:192")))
                }) { Text(stringResource(R.string.samu_call)) }
            },
        )
    }
    restDialogFor?.let { exercise ->
        RestDialog(
            exerciseName = exercise.exerciseName,
            initial = exercise.restSeconds,
            onDismiss = { restDialogFor = null },
            onSave = { seconds ->
                actions.onSetRest(exercise.exerciseId, seconds)
                restDialogFor = null
            },
        )
    }

    Scaffold(
        topBar = {
            MalhouTopBar(
                stringResource(R.string.active_title),
                onBack = actions.onBack,
                onSamu = actions.onSymptom,
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Column(Modifier.navigationBarsPadding()) {
                    if (restLeft > 0) {
                        RestBar(
                            secondsLeft = restLeft,
                            nextName = ordered.firstOrNull { it.exerciseId == restNext }?.exerciseName,
                            onAdjust = { delta ->
                                restEndsAt = (restEndsAt + delta * 1000L).coerceAtLeast(now())
                            },
                            onSkip = { restEndsAt = 0L },
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        OutlinedButton(
                            onClick = actions.onAdd,
                            modifier = Modifier.weight(1f).height(PrimaryButtonHeight),
                        ) { Text(stringResource(R.string.add_exercise_short), maxLines = 1) }
                        Button(
                            onClick = actions.onFinish,
                            modifier = Modifier.weight(1f).height(PrimaryButtonHeight),
                        ) { Text(stringResource(R.string.finish_workout), maxLines = 1) }
                    }
                }
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            state = listState,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (ordered.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.active_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                }
            }
            items(ordered, key = { it.exerciseId }) { exercise ->
                val logged = sets.filter { it.exerciseId == exercise.exerciseId }
                val kind = kinds[exercise.exerciseId] ?: SetKind.WORK
                val last = logged.lastOrNull { it.kind != SetKind.WARMUP } ?: logged.lastOrNull()
                val isLastOfList = exercise == ordered.last()
                ExerciseCard(
                    exercise = exercise,
                    groupLabel = groupLabels[exercise.exerciseId],
                    isNext = restLeft > 0 && restNext == exercise.exerciseId,
                    logged = logged,
                    kind = kind,
                    canContinue = logged.any { it.kind != SetKind.WARMUP },
                    canLinkNext = !isLastOfList,
                    repsText = reps[exercise.exerciseId] ?: last?.reps?.toString().orEmpty(),
                    loadText = loads[exercise.exerciseId] ?: last?.loadKg?.let { formatKg(it) }.orEmpty(),
                    error = error?.takeIf { it.first == exercise.exerciseId }?.second,
                    onReps = { reps[exercise.exerciseId] = it.filter { ch -> ch.isDigit() }.take(3) },
                    onLoad = { loads[exercise.exerciseId] = it.take(7) },
                    onKind = { kinds[exercise.exerciseId] = it },
                    onRest = { restDialogFor = exercise },
                    onLinkNext = { actions.onLinkNext(exercise.exerciseId) },
                    onUnlink = { actions.onUnlink(exercise.exerciseId) },
                    onRemove = { actions.onRemove(exercise.exerciseId) },
                    onDeleteSet = actions.onDeleteSet,
                    onSave = { repsText, loadText ->
                        val parsedReps = repsText.toIntOrNull()
                        if (parsedReps == null) {
                            error = exercise.exerciseId to SetProblem.REPS
                            return@ExerciseCard
                        }
                        val parsedLoad =
                            when (val parsed = parseLoad(loadText)) {
                                LoadParse.Invalid -> {
                                    error = exercise.exerciseId to SetProblem.LOAD
                                    return@ExerciseCard
                                }
                                is LoadParse.Ok -> parsed.kg
                            }
                        scope.launch {
                            val problem = actions.onLog(exercise.exerciseId, parsedReps, parsedLoad, kind)
                            error = problem?.let { exercise.exerciseId to it }
                            if (problem != null) return@launch
                            // Drop e rest-pause são pontuais: volta para série normal.
                            if (kind.continuesPrevious) kinds[exercise.exerciseId] = SetKind.WORK
                            val plan = SetPlanning.restAfter(ordered, exercise.exerciseId, kind)
                            restNext = plan.nextExerciseId
                            restEndsAt = if (plan.seconds > 0) now() + plan.seconds * 1000L else 0L
                            val target = ordered.indexOfFirst { it.exerciseId == plan.nextExerciseId }
                            if (plan.nextExerciseId != exercise.exerciseId && target >= 0) {
                                listState.animateScrollToItem(target)
                            }
                        }
                    },
                )
            }
        }
    }
}

/** "A1", "A2" for the first bi-set, "B1"… for the next one. */
internal fun groupLabels(ordered: List<WorkoutExerciseRef>): Map<String, String> {
    val groups = ordered.mapNotNull { it.groupId }.distinct()
    return ordered.filter { it.groupId != null }.groupBy { it.groupId }.flatMap { (group, members) ->
        val letter = 'A' + groups.indexOf(group)
        members.sortedBy { it.orderIndex }.mapIndexed { i, ex -> ex.exerciseId to "$letter${i + 1}" }
    }.toMap()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseCard(
    exercise: WorkoutExerciseRef,
    groupLabel: String?,
    isNext: Boolean,
    logged: List<WorkoutSetLog>,
    kind: SetKind,
    canContinue: Boolean,
    canLinkNext: Boolean,
    repsText: String,
    loadText: String,
    error: SetProblem?,
    onReps: (String) -> Unit,
    onLoad: (String) -> Unit,
    onKind: (SetKind) -> Unit,
    onRest: () -> Unit,
    onLinkNext: () -> Unit,
    onUnlink: () -> Unit,
    onRemove: () -> Unit,
    onDeleteSet: (String) -> Unit,
    onSave: (reps: String, load: String) -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    Card(
        border =
            when {
                isNext -> BorderStroke(2.dp, accent)
                groupLabel != null -> BorderStroke(1.dp, accent.copy(alpha = 0.5f))
                else -> null
            },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (groupLabel != null) {
                    Text(
                        groupLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier =
                            Modifier
                                .background(accent, RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                Text(
                    exercise.exerciseName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (logged.isEmpty()) {
                    IconButton(onClick = onRemove) {
                        Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.remove_exercise))
                    }
                }
            }
            if (isNext) {
                Text(
                    stringResource(R.string.up_next),
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(
                    onClick = onRest,
                    label = { Text(stringResource(R.string.rest_chip, formatRest(exercise.restSeconds))) },
                    leadingIcon = { Icon(Icons.Filled.Timer, contentDescription = null, Modifier.size(18.dp)) },
                )
                if (groupLabel != null) {
                    AssistChip(
                        onClick = onUnlink,
                        label = { Text(stringResource(R.string.unlink_group)) },
                        leadingIcon = { Icon(Icons.Filled.LinkOff, contentDescription = null, Modifier.size(18.dp)) },
                    )
                }
                if (canLinkNext) {
                    AssistChip(
                        onClick = onLinkNext,
                        label = { Text(stringResource(R.string.link_next)) },
                        leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null, Modifier.size(18.dp)) },
                    )
                }
            }
            if (logged.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    logged.forEach { set -> SetLine(set, onDelete = { onDeleteSet(set.id) }) }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SetKind.entries.forEach { option ->
                    FilterChip(
                        selected = kind == option,
                        onClick = { onKind(option) },
                        enabled = !option.continuesPrevious || canContinue,
                        label = { Text(kindLabel(option)) },
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = repsText,
                    onValueChange = onReps,
                    modifier = Modifier.weight(1f),
                    label = { Text(stringResource(R.string.reps), maxLines = 1) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = loadText,
                    onValueChange = onLoad,
                    modifier = Modifier.weight(1f),
                    label = { Text(stringResource(R.string.load_short), maxLines = 1) },
                    placeholder = { Text(stringResource(R.string.load_optional), maxLines = 1) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
            }
            if (error != null) {
                Text(errorMessage(error), color = MaterialTheme.colorScheme.error)
            }
            FilledTonalButton(
                onClick = { onSave(repsText, loadText) },
                modifier = Modifier.fillMaxWidth().height(52.dp),
            ) {
                Text(saveLabel(kind, logged), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** One logged set: number, reps × load, and the kind when it is not a plain set. */
@Composable
fun SetLine(
    set: WorkoutSetLog,
    onDelete: (() -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth().padding(start = if (set.kind.continuesPrevious) 20.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            setNumberLabel(set),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.widthIn(min = 40.dp),
        )
        val load = set.loadKg
        Text(
            if (load == null) {
                stringResource(R.string.set_line_reps, set.reps)
            } else {
                stringResource(R.string.set_line_reps_load, set.reps, formatKg(load))
            },
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        if (set.kind != SetKind.WORK) {
            Text(
                kindLabel(set.kind),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
            )
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Filled.Close,
                    contentDescription = stringResource(R.string.delete_set),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun setNumberLabel(set: WorkoutSetLog): String =
    when {
        set.kind == SetKind.WARMUP -> stringResource(R.string.warmup_number, set.subIndex)
        set.subIndex > 0 -> "↳"
        else -> set.setNumber.toString()
    }

@Composable
private fun kindLabel(kind: SetKind): String =
    stringResource(
        when (kind) {
            SetKind.WARMUP -> R.string.kind_warmup
            SetKind.WORK -> R.string.kind_work
            SetKind.FAILURE -> R.string.kind_failure
            SetKind.DROP -> R.string.kind_drop
            SetKind.REST_PAUSE -> R.string.kind_rest_pause
        },
    )

@Composable
private fun saveLabel(
    kind: SetKind,
    logged: List<WorkoutSetLog>,
): String {
    val slot = SetPlanning.slotFor(logged, kind)
    return when {
        kind == SetKind.WARMUP -> stringResource(R.string.save_warmup)
        kind == SetKind.DROP -> stringResource(R.string.save_drop)
        kind == SetKind.REST_PAUSE -> stringResource(R.string.save_rest_pause)
        else -> stringResource(R.string.save_set_n, slot?.setNumber ?: 1)
    }
}

@Composable
private fun RestBar(
    secondsLeft: Int,
    nextName: String?,
    onAdjust: (Int) -> Unit,
    onSkip: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.rest_label).uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                if (nextName != null) {
                    Text(
                        stringResource(R.string.rest_next, nextName),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                formatClock(secondsLeft),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { onAdjust(-SetPlanning.REST_STEP_SECONDS) }, Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.rest_minus),
                    maxLines = 1,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            TextButton(onClick = { onAdjust(SetPlanning.REST_STEP_SECONDS) }, Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.rest_plus),
                    maxLines = 1,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            TextButton(onClick = onSkip, Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.rest_skip),
                    maxLines = 1,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RestDialog(
    exerciseName: String,
    initial: Int,
    onDismiss: () -> Unit,
    onSave: (Int) -> Unit,
) {
    var value by remember { mutableIntStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rest_dialog_title), maxLines = 1) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(exerciseName, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { value = SetPlanning.clampRest(value - SetPlanning.REST_STEP_SECONDS) }) {
                        Text("−15")
                    }
                    Text(
                        formatRest(value),
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    OutlinedButton(onClick = { value = SetPlanning.clampRest(value + SetPlanning.REST_STEP_SECONDS) }) {
                        Text("+15")
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(45, 60, 90, 120, 180).forEach { preset ->
                        FilterChip(
                            selected = value == preset,
                            onClick = { value = preset },
                            label = { Text(formatRest(preset)) },
                        )
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { onSave(value) }) { Text(stringResource(R.string.confirmar)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancelar)) } },
    )
}

/** 90 → "1:30", 45 → "45 s". */
internal fun formatRest(seconds: Int): String = if (seconds < 60) "$seconds s" else formatClock(seconds)

internal fun formatClock(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)

@Composable
private fun errorMessage(problem: SetProblem): String =
    when (problem) {
        SetProblem.REPS -> stringResource(R.string.reps_error)
        SetProblem.LOAD -> stringResource(R.string.load_error)
        SetProblem.CLOSED -> stringResource(R.string.closed_error)
        SetProblem.NO_PREVIOUS_SET -> stringResource(R.string.no_previous_set_error)
    }
