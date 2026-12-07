package br.com.malhou.ui.workout

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.malhou.R
import br.com.malhou.domain.SetKind
import br.com.malhou.domain.WorkoutExerciseRef
import br.com.malhou.domain.WorkoutSetLog
import br.com.malhou.routine.PreviousSet
import br.com.malhou.routine.SetPrefill
import br.com.malhou.ui.LoadParse
import br.com.malhou.ui.components.MalhouOutlinedButton
import br.com.malhou.ui.components.MalhouTextButton
import br.com.malhou.ui.components.PrimaryButtonHeight
import br.com.malhou.ui.formatKg
import br.com.malhou.ui.parseLoad
import br.com.malhou.ui.theme.MalhouText
import br.com.malhou.workout.SetPlanning
import br.com.malhou.workout.SetProblem
import br.com.malhou.workout.SetSlot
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
    val onAcknowledgeSafety: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/** Rest state the screen starts with (used by the gallery to show the rest panel). */
data class RestPreview(
    val endsAt: Long,
    val totalSeconds: Int,
    val nextExerciseId: String,
    val minimized: Boolean = false,
)

@Composable
fun ActiveWorkoutScreen(
    exercises: List<WorkoutExerciseRef>,
    sets: List<WorkoutSetLog>,
    showSafetyWarning: Boolean,
    actions: ActiveWorkoutActions,
    title: String? = null,
    startedAtEpochMs: Long? = null,
    previous: Map<String, List<PreviousSet>> = emptyMap(),
    initialRest: RestPreview? = null,
    now: () -> Long = System::currentTimeMillis,
) {
    val reps = remember { mutableStateMapOf<String, String>() }
    val loads = remember { mutableStateMapOf<String, String>() }
    val kinds = remember { mutableStateMapOf<String, SetKind>() }
    val expanded = remember { mutableStateMapOf<String, Boolean>() }
    var error by remember { mutableStateOf<Pair<String, SetProblem>?>(null) }
    // Hora em que o descanso acaba: sobrevive a rotação e não atrasa se a tela travar.
    var restEndsAt by rememberSaveable { mutableLongStateOf(initialRest?.endsAt ?: 0L) }
    var restTotal by rememberSaveable { mutableIntStateOf(initialRest?.totalSeconds ?: 0) }
    var restNext by rememberSaveable { mutableStateOf(initialRest?.nextExerciseId) }
    var restMinimized by rememberSaveable { mutableStateOf(initialRest?.minimized ?: false) }
    var restInBiset by rememberSaveable { mutableStateOf(false) }
    var savedLine by rememberSaveable { mutableStateOf<String?>(null) }
    var restLeft by remember { mutableIntStateOf(0) }
    var restDialogFor by remember { mutableStateOf<WorkoutExerciseRef?>(null) }
    var elapsed by remember { mutableLongStateOf(0L) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val ordered = exercises.sortedBy { it.orderIndex }
    val groupLabels = groupLabels(ordered)
    val plannedTotal = ordered.sumOf { it.targetSets }
    val workDone = sets.count { it.kind != SetKind.WARMUP && it.subIndex == 0 }

    LaunchedEffect(restEndsAt) {
        while (true) {
            val left = ((restEndsAt - now()) / 1000.0).let { kotlin.math.ceil(it).toInt() }.coerceAtLeast(0)
            if (restLeft > 0 && left == 0) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            restLeft = left
            if (left == 0) break
            delay(250)
        }
    }
    LaunchedEffect(startedAtEpochMs) {
        if (startedAtEpochMs == null) return@LaunchedEffect
        while (true) {
            elapsed = ((now() - startedAtEpochMs) / 1000L).coerceAtLeast(0L)
            delay(1000)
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
                MalhouOutlinedButton(onClick = {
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

    fun suggestionFor(
        exercise: WorkoutExerciseRef,
        kind: SetKind,
    ): PreviousSet {
        val logged = sets.filter { it.exerciseId == exercise.exerciseId }
        val today =
            logged.filter {
                it.kind != SetKind.WARMUP && it.subIndex == 0
            }.map { PreviousSet(it.setNumber, it.reps, it.loadKg) }
        val slot = SetPlanning.slotFor(logged, kind) ?: SetSlot(1, 0)
        val base =
            SetPrefill.suggest(
                maxOf(slot.setNumber, 1),
                previous[exercise.exerciseId].orEmpty(),
                exercise.targetReps,
                exercise.targetLoadKg,
                today,
            )
        return when (kind) {
            SetKind.DROP, SetKind.REST_PAUSE -> {
                val last = logged.lastOrNull { it.kind != SetKind.WARMUP }
                PreviousSet(
                    slot.setNumber,
                    last?.reps ?: base.reps,
                    if (kind == SetKind.DROP) SetPrefill.dropLoad(last?.loadKg) else last?.loadKg,
                )
            }
            SetKind.WARMUP -> base.copy(setNumber = 0, loadKg = SetPrefill.dropLoad(base.loadKg))
            else -> base
        }
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            topBar = {
                WorkoutHeader(
                    title = title ?: stringResource(R.string.active_title),
                    subtitle =
                        if (plannedTotal > 0) {
                            stringResource(R.string.sets_progress, workDone, plannedTotal)
                        } else {
                            stringResource(R.string.sets_done_count, workDone)
                        },
                    clock = if (startedAtEpochMs != null) formatClock(elapsed.toInt()) else null,
                    progress = if (plannedTotal > 0) workDone.toFloat() / plannedTotal else null,
                    onBack = actions.onBack,
                )
            },
            bottomBar = {
                Surface(tonalElevation = 3.dp) {
                    Column(Modifier.navigationBarsPadding()) {
                        if (restLeft > 0 && restMinimized) {
                            RestBar(
                                secondsLeft = restLeft,
                                nextName = ordered.firstOrNull { it.exerciseId == restNext }?.exerciseName,
                                onAdjust = { delta -> restEndsAt = (restEndsAt + delta * 1000L).coerceAtLeast(now()) },
                                onSkip = { restEndsAt = 0L },
                                onExpand = { restMinimized = false },
                            )
                        }
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            MalhouOutlinedButton(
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
                    val id = exercise.exerciseId
                    val logged = sets.filter { it.exerciseId == id }
                    val kind = kinds[id] ?: SetKind.WORK
                    val suggestion = suggestionFor(exercise, kind)
                    val done = logged.count { it.kind != SetKind.WARMUP && it.subIndex == 0 }
                    val complete = exercise.targetSets > 0 && done >= exercise.targetSets && expanded[id] != true
                    ExerciseCard(
                        exercise = exercise,
                        groupLabel = groupLabels[id],
                        round = roundLabel(ordered, sets, exercise),
                        isNext = restLeft > 0 && restNext == id,
                        logged = logged,
                        previous = previous[id].orEmpty(),
                        kind = kind,
                        complete = complete,
                        canContinue = logged.any { it.kind != SetKind.WARMUP },
                        canLinkNext = exercise != ordered.last(),
                        repsText = reps[id] ?: suggestion.reps.toString(),
                        loadText = loads[id] ?: suggestion.loadKg?.let { formatKg(it) }.orEmpty(),
                        error = error?.takeIf { it.first == id }?.second,
                        actions =
                            CardActions(
                                onReps = { reps[id] = it.filter { ch -> ch.isDigit() }.take(3) },
                                onLoad = { loads[id] = it.take(7) },
                                onKind = {
                                    kinds[id] = it
                                    reps.remove(id)
                                    loads.remove(id)
                                },
                                onExpand = { expanded[id] = true },
                                onRest = { restDialogFor = exercise },
                                onLinkNext = { actions.onLinkNext(id) },
                                onUnlink = { actions.onUnlink(id) },
                                onRemove = { actions.onRemove(id) },
                                onDeleteSet = actions.onDeleteSet,
                            ),
                        onSave = { repsText, loadText ->
                            val parsedReps = repsText.toIntOrNull()
                            if (parsedReps == null) {
                                error = id to SetProblem.REPS
                                return@ExerciseCard
                            }
                            val parsedLoad =
                                when (val parsed = parseLoad(loadText)) {
                                    LoadParse.Invalid -> {
                                        error = id to SetProblem.LOAD
                                        return@ExerciseCard
                                    }
                                    is LoadParse.Ok -> parsed.kg
                                }
                            scope.launch {
                                val problem = actions.onLog(id, parsedReps, parsedLoad, kind)
                                error = problem?.let { id to it }
                                if (problem != null) return@launch
                                reps.remove(id)
                                loads.remove(id)
                                expanded.remove(id)
                                // Drop e rest-pause são pontuais: volta para série normal.
                                if (kind.continuesPrevious || kind == SetKind.WARMUP) kinds[id] = SetKind.WORK
                                val plan = SetPlanning.restAfter(ordered, id, kind)
                                restNext = plan.nextExerciseId
                                restTotal = plan.seconds
                                restInBiset = groupLabels[id] != null && kind != SetKind.WARMUP
                                restMinimized = false
                                savedLine =
                                    exercise.exerciseName + " · " +
                                    (parsedLoad?.let { "$parsedReps × ${formatKg(it)} kg" } ?: "$parsedReps reps")
                                restEndsAt = if (plan.seconds > 0) now() + plan.seconds * 1000L else 0L
                                val target = ordered.indexOfFirst { it.exerciseId == plan.nextExerciseId }
                                if (plan.nextExerciseId != id && target >= 0) {
                                    listState.animateScrollToItem(target)
                                }
                            }
                        },
                    )
                }
            }
        }
        if (restLeft > 0 && !restMinimized) {
            val next = ordered.firstOrNull { it.exerciseId == restNext }
            RestPanel(
                secondsLeft = restLeft,
                totalSeconds = maxOf(restTotal, restLeft),
                inBiset = restInBiset,
                savedLine = savedLine,
                upNext =
                    next?.let {
                        val s = suggestionFor(it, SetKind.WORK)
                        UpNext(
                            label = groupLabels[it.exerciseId],
                            name = it.exerciseName,
                            setNumber = s.setNumber,
                            detail = s.loadKg?.let { kg -> "${s.reps} × ${formatKg(kg)} kg" } ?: "${s.reps} reps",
                        )
                    },
                onAdjust = { delta -> restEndsAt = (restEndsAt + delta * 1000L).coerceAtLeast(now()) },
                onSkip = { restEndsAt = 0L },
                onMinimize = { restMinimized = true },
            )
        }
    }
}

@Composable
private fun WorkoutHeader(
    title: String,
    subtitle: String,
    clock: String?,
    progress: Float?,
    onBack: () -> Unit,
) {
    Column(Modifier.background(MaterialTheme.colorScheme.background).padding(top = 0.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, end = 16.dp)
                .statusBarsPadding(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    title.uppercase(),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (clock != null) {
                Text(
                    clock,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (progress != null) {
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                drawStopIndicator = {},
            )
        }
    }
}

/** "Bi-set · rodada 2 de 3" for the exercise's group, null when it is not in one. */
@Composable
private fun roundLabel(
    ordered: List<WorkoutExerciseRef>,
    sets: List<WorkoutSetLog>,
    exercise: WorkoutExerciseRef,
): String? {
    val group = SetPlanning.groupOf(ordered, exercise.exerciseId)
    if (group.size < 2) return null
    val doneByMember =
        group.map { member ->
            sets.count { it.exerciseId == member.exerciseId && it.kind != SetKind.WARMUP && it.subIndex == 0 }
        }
    val round = doneByMember.min() + 1
    val target = group.maxOf { it.targetSets }
    return if (target > 0) {
        stringResource(R.string.biset_round, round.coerceAtMost(target), target)
    } else {
        stringResource(R.string.biset_round_open, round)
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

private class CardActions(
    val onReps: (String) -> Unit,
    val onLoad: (String) -> Unit,
    val onKind: (SetKind) -> Unit,
    val onExpand: () -> Unit,
    val onRest: () -> Unit,
    val onLinkNext: () -> Unit,
    val onUnlink: () -> Unit,
    val onRemove: () -> Unit,
    val onDeleteSet: (String) -> Unit,
)

private val SetNumberWidth = 52.dp
private val CheckWidth = 52.dp

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExerciseCard(
    exercise: WorkoutExerciseRef,
    groupLabel: String?,
    round: String?,
    isNext: Boolean,
    logged: List<WorkoutSetLog>,
    previous: List<PreviousSet>,
    kind: SetKind,
    complete: Boolean,
    canContinue: Boolean,
    canLinkNext: Boolean,
    repsText: String,
    loadText: String,
    error: SetProblem?,
    actions: CardActions,
    onSave: (reps: String, load: String) -> Unit,
) {
    val accent = MaterialTheme.colorScheme.primary
    val done = logged.count { it.kind != SetKind.WARMUP && it.subIndex == 0 }
    if (complete) {
        val best = logged.filter { it.kind != SetKind.WARMUP }.mapNotNull { it.loadKg }.maxOrNull()
        Card(
            onClick = actions.onExpand,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        ) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                if (groupLabel != null) GroupBadge(groupLabel, MaterialTheme.colorScheme.surfaceContainerHighest)
                Text(
                    exercise.exerciseName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                )
                Text(
                    stringResource(R.string.exercise_done, done, exercise.targetSets) +
                        (best?.let { " · ${formatKg(it)} kg" } ?: ""),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.inversePrimary,
                    maxLines = 1,
                )
                Icon(
                    Icons.Filled.Check,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }
        return
    }
    var menu by remember { mutableStateOf(false) }
    Card(
        border =
            if (isNext || groupLabel != null) {
                BorderStroke(
                    2.dp,
                    accent,
                )
            } else {
                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(
            Modifier.padding(start = 14.dp, end = 8.dp, top = 6.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (round != null) {
                Text(
                    round.uppercase(),
                    style = MalhouText.Eyebrow,
                    color = MaterialTheme.colorScheme.inversePrimary,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (groupLabel != null) GroupBadge(groupLabel, accent)
                Text(
                    exercise.exerciseName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(horizontal = if (groupLabel != null) 8.dp else 0.dp),
                )
                Box {
                    IconButton(onClick = { menu = true }) {
                        Icon(Icons.Filled.MoreHoriz, contentDescription = stringResource(R.string.routine_more))
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.rest_dialog_title)) },
                            onClick = {
                                menu = false
                                actions.onRest()
                            },
                        )
                        if (canLinkNext) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.link_next)) }, onClick = {
                                menu = false
                                actions.onLinkNext()
                            })
                        }
                        if (groupLabel != null) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.unlink_group)) }, onClick = {
                                menu = false
                                actions.onUnlink()
                            })
                        }
                        if (logged.isEmpty()) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.remove_exercise)) }, onClick = {
                                menu = false
                                actions.onRemove()
                            })
                        }
                    }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(end = 6.dp)) {
                previousLine(previous)?.let {
                    Text(
                        stringResource(R.string.last_time, it),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    "⏱ " + stringResource(R.string.rest_chip, formatRest(exercise.restSeconds)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.inversePrimary,
                    modifier = Modifier.clickable(onClick = actions.onRest),
                )
            }
            Row(Modifier.padding(end = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeaderCell(stringResource(R.string.set_column), Modifier.width(SetNumberWidth))
                HeaderCell(stringResource(R.string.routine_reps), Modifier.weight(1f))
                HeaderCell(stringResource(R.string.routine_load), Modifier.weight(1f))
                Box(Modifier.width(CheckWidth))
            }
            logged.forEach { set -> DoneRow(set, onDelete = { actions.onDeleteSet(set.id) }) }
            val slot = SetPlanning.slotFor(logged, kind)
            CurrentRow(
                label = currentLabel(kind, slot?.setNumber ?: 1, slot?.subIndex ?: 0),
                isDrop = kind.continuesPrevious,
                repsText = repsText,
                loadText = loadText,
                onReps = actions.onReps,
                onLoad = actions.onLoad,
                onSave = { onSave(repsText, loadText) },
                saveDescription = stringResource(R.string.mark_set, slot?.setNumber ?: 1),
            )
            if (kind == SetKind.DROP) {
                Text(
                    stringResource(R.string.drop_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(end = 6.dp)
                            .background(MaterialTheme.colorScheme.tertiaryContainer)
                            .padding(10.dp),
                )
            }
            val nextNumber = (slot?.setNumber ?: done + 1).coerceAtLeast(done + 1)
            val firstPlanned = nextNumber + if (kind == SetKind.WORK || kind == SetKind.FAILURE) 1 else 0
            for (n in firstPlanned..exercise.targetSets) {
                val s = SetPrefill.suggest(n, previous, exercise.targetReps, exercise.targetLoadKg)
                PlannedRow(n, s)
            }
            if (error != null) {
                Text(errorMessage(error), color = MaterialTheme.colorScheme.error)
            }
            Text(
                stringResource(R.string.next_kind).uppercase(),
                style = MalhouText.Eyebrow,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(end = 6.dp)) {
                SetKind.entries.forEach { option ->
                    FilterChip(
                        selected = kind == option,
                        onClick = { actions.onKind(option) },
                        enabled = !option.continuesPrevious || canContinue,
                        label = { Text(kindLabel(option)) },
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupBadge(
    label: String,
    color: Color,
) {
    Text(
        label,
        style = MaterialTheme.typography.labelLarge,
        color =
            if (color == MaterialTheme.colorScheme.primary) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        modifier = Modifier.background(color).padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
private fun HeaderCell(
    text: String,
    modifier: Modifier,
) {
    Text(
        text.uppercase(),
        style = MalhouText.Eyebrow,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
    )
}

private fun previousLine(previous: List<PreviousSet>): String? {
    if (previous.isEmpty()) return null
    val top = previous.maxByOrNull { it.loadKg ?: 0.0 } ?: return null
    return "${previous.size} × ${top.reps}" + (top.loadKg?.let { " · ${formatKg(it)} kg" } ?: "")
}

@Composable
private fun currentLabel(
    kind: SetKind,
    setNumber: Int,
    subIndex: Int,
): String =
    when (kind) {
        SetKind.WARMUP -> stringResource(R.string.warmup_number, subIndex)
        SetKind.DROP, SetKind.REST_PAUSE -> stringResource(R.string.drop_label, subIndex)
        else -> setNumber.toString()
    }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DoneRow(
    set: WorkoutSetLog,
    onDelete: () -> Unit,
) {
    var confirm by remember { mutableStateOf(false) }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text(stringResource(R.string.delete_set)) },
            confirmButton = {
                Button(onClick = {
                    confirm = false
                    onDelete()
                }) { Text(stringResource(R.string.delete_set)) }
            },
            dismissButton = {
                MalhouTextButton(
                    onClick = { confirm = false },
                ) { Text(stringResource(R.string.cancelar)) }
            },
        )
    }
    val green = MaterialTheme.colorScheme.primaryContainer
    val nested = set.subIndex > 0 && set.kind != SetKind.WARMUP
    Row(
        Modifier
            .padding(start = if (nested) 16.dp else 0.dp, end = 6.dp)
            .combinedClickable(onClick = {}, onLongClick = { confirm = true }),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            when {
                set.kind == SetKind.WARMUP -> stringResource(R.string.warmup_number, set.subIndex)
                nested -> stringResource(R.string.drop_label, set.subIndex)
                else -> set.setNumber.toString()
            },
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color =
                if (nested || set.kind == SetKind.WARMUP) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.primary
                },
            maxLines = 1,
            modifier = Modifier.width(SetNumberWidth - if (nested) 16.dp else 0.dp),
        )
        ValueCell(set.reps.toString(), green, Modifier.weight(1f))
        ValueCell(set.loadKg?.let { formatKg(it) } ?: "—", green, Modifier.weight(1f))
        IconButton(onClick = {
            confirm = true
        }, modifier = Modifier.size(CheckWidth, 44.dp).background(MaterialTheme.colorScheme.primary)) {
            Icon(
                Icons.Filled.Check,
                contentDescription = stringResource(R.string.delete_set),
                tint = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

@Composable
private fun ValueCell(
    text: String,
    color: Color,
    modifier: Modifier,
) {
    Box(
        modifier.heightIn(min = 44.dp).background(color).padding(horizontal = 10.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            maxLines = 1,
        )
    }
}

@Composable
private fun CurrentRow(
    label: String,
    isDrop: Boolean,
    repsText: String,
    loadText: String,
    onReps: (String) -> Unit,
    onLoad: (String) -> Unit,
    onSave: () -> Unit,
    saveDescription: String,
) {
    val yellow = MaterialTheme.colorScheme.tertiary
    Row(
        Modifier.padding(start = if (isDrop) 16.dp else 0.dp, end = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (isDrop) yellow else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            modifier = Modifier.width(SetNumberWidth - if (isDrop) 16.dp else 0.dp),
        )
        NumberField(repsText, onReps, KeyboardType.Number, yellow, stringResource(R.string.reps), Modifier.weight(1f))
        NumberField(
            loadText,
            onLoad,
            KeyboardType.Decimal,
            MaterialTheme.colorScheme.outline,
            stringResource(R.string.load_short),
            Modifier.weight(1f),
        )
        IconButton(
            onClick = onSave,
            modifier = Modifier.size(CheckWidth, 52.dp).border(BorderStroke(2.dp, yellow)),
        ) {
            Icon(Icons.Filled.Check, contentDescription = saveDescription, tint = yellow)
        }
    }
}

@Composable
private fun NumberField(
    value: String,
    onChange: (String) -> Unit,
    type: KeyboardType,
    borderColor: Color,
    description: String,
    modifier: Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        modifier = modifier.androidxSemanticsLabel(description),
        textStyle = MaterialTheme.typography.titleMedium,
        keyboardOptions = KeyboardOptions(keyboardType = type),
        singleLine = true,
        colors =
            OutlinedTextFieldDefaults.colors(
                unfocusedBorderColor = borderColor,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            ),
    )
}

private fun Modifier.androidxSemanticsLabel(label: String): Modifier = this.semantics { contentDescription = label }

@Composable
private fun PlannedRow(
    number: Int,
    suggestion: PreviousSet,
) {
    val muted = MaterialTheme.colorScheme.outline
    Row(
        Modifier.padding(end = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            number.toString(),
            style = MaterialTheme.typography.labelLarge,
            color = muted,
            modifier = Modifier.width(SetNumberWidth),
        )
        DashedCell(suggestion.reps.toString(), Modifier.weight(1f))
        DashedCell(suggestion.loadKg?.let { formatKg(it) } ?: "—", Modifier.weight(1f))
        Box(Modifier.width(CheckWidth))
    }
}

@Composable
private fun DashedCell(
    text: String,
    modifier: Modifier,
) {
    Box(
        modifier
            .heightIn(min = 40.dp)
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant))
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.outline, maxLines = 1)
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
                color = MaterialTheme.colorScheme.inversePrimary,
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
    onExpand: () -> Unit = {},
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer)
            .clickable(onClick = onExpand)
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
            MalhouTextButton(onClick = { onAdjust(-SetPlanning.REST_STEP_SECONDS) }, Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.rest_minus),
                    maxLines = 1,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            MalhouTextButton(onClick = { onAdjust(SetPlanning.REST_STEP_SECONDS) }, Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.rest_plus),
                    maxLines = 1,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            MalhouTextButton(onClick = onSkip, Modifier.weight(1f)) {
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
internal fun RestDialog(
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
                    MalhouOutlinedButton(
                        onClick = { value = SetPlanning.clampRest(value - SetPlanning.REST_STEP_SECONDS) },
                    ) {
                        Text("−15")
                    }
                    Text(
                        formatRest(value),
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                    MalhouOutlinedButton(
                        onClick = { value = SetPlanning.clampRest(value + SetPlanning.REST_STEP_SECONDS) },
                    ) {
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
        dismissButton = { MalhouTextButton(onClick = onDismiss) { Text(stringResource(R.string.cancelar)) } },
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
