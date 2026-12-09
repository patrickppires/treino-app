package br.com.malhou.ui.routine

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.malhou.R
import br.com.malhou.routine.RoutineExercise
import br.com.malhou.routine.RoutineRotation
import br.com.malhou.ui.LoadParse
import br.com.malhou.ui.components.MalhouBottomBar
import br.com.malhou.ui.components.MalhouOutlinedButton
import br.com.malhou.ui.components.MalhouTextButton
import br.com.malhou.ui.components.MalhouTopBar
import br.com.malhou.ui.components.PrimaryButtonHeight
import br.com.malhou.ui.formatKg
import br.com.malhou.ui.home.HomeRoutine
import br.com.malhou.ui.parseLoad
import br.com.malhou.ui.theme.MalhouText
import br.com.malhou.ui.workout.RestDialog
import br.com.malhou.ui.workout.formatRest
import br.com.malhou.ui.workout.groupLabels

class RoutinesActions(
    val onOpen: (String) -> Unit = {},
    val onTrain: (String) -> Unit = {},
    val onMove: (String, Int) -> Unit = { _, _ -> },
    val onCreate: (String) -> Unit = {},
    val onTemplates: () -> Unit = {},
    val onBack: () -> Unit = {},
    val onTab: ((String) -> Unit)? = null,
)

@Composable
fun RoutinesScreen(
    routines: List<HomeRoutine>,
    todayId: String?,
    actions: RoutinesActions,
) {
    var creating by remember { mutableStateOf(false) }
    if (creating) {
        NameDialog(
            title = stringResource(R.string.routine_new),
            label = stringResource(R.string.routine_name_label),
            placeholder = stringResource(R.string.routine_name_hint),
            initial = "",
            onDismiss = { creating = false },
            onSave = {
                creating = false
                actions.onCreate(it)
            },
        )
    }
    Scaffold(
        topBar = {
            MalhouTopBar(
                stringResource(R.string.routines_title),
                onBack = if (actions.onTab == null) actions.onBack else null,
            )
        },
        bottomBar = {
            Column {
                if (routines.isNotEmpty()) {
                    Surface(tonalElevation = 3.dp) {
                        Row(
                            Modifier
                                .then(if (actions.onTab == null) Modifier.navigationBarsPadding() else Modifier)
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            MalhouOutlinedButton(
                                onClick = actions.onTemplates,
                                modifier = Modifier.weight(1f).height(PrimaryButtonHeight),
                            ) { Text(stringResource(R.string.templates_open), maxLines = 1) }
                            Button(
                                onClick = { creating = true },
                                modifier = Modifier.weight(1f).height(PrimaryButtonHeight),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null)
                                Text(stringResource(R.string.routine_new), Modifier.padding(start = 6.dp), maxLines = 1)
                            }
                        }
                    }
                }
                actions.onTab?.let { MalhouBottomBar("routines", it) }
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (routines.isEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(stringResource(R.string.routines_start_title), style = MaterialTheme.typography.titleLarge)
                        StartOption(
                            title = stringResource(R.string.routines_start_templates),
                            subtitle = stringResource(R.string.routines_start_templates_sub),
                            primary = true,
                            onClick = actions.onTemplates,
                        )
                        StartOption(
                            title = stringResource(R.string.routines_start_blank),
                            subtitle = stringResource(R.string.routines_start_blank_sub),
                            primary = false,
                            onClick = { creating = true },
                        )
                    }
                }
            }
            if (routines.isNotEmpty()) {
                item {
                    Text(
                        stringResource(R.string.routines_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            itemsIndexed(routines, key = { _, r -> r.id }) { index, routine ->
                RoutineRow(
                    routine = routine,
                    isToday = routine.id == todayId,
                    canUp = index > 0,
                    canDown = index < routines.lastIndex,
                    actions = actions,
                )
            }
        }
    }
}

@Composable
private fun StartOption(
    title: String,
    subtitle: String,
    primary: Boolean,
    onClick: () -> Unit,
) {
    Card(
        onClick = onClick,
        colors =
            CardDefaults.cardColors(
                containerColor = if (primary) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                contentColor = if (primary) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun RoutineRow(
    routine: HomeRoutine,
    isToday: Boolean,
    canUp: Boolean,
    canDown: Boolean,
    actions: RoutinesActions,
) {
    Card(
        onClick = { actions.onOpen(routine.id) },
        border = if (isToday) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Row(
            Modifier.padding(start = 14.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                routine.letter,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.widthIn(min = 36.dp),
            )
            Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                Text(
                    routine.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(R.string.routine_exercises, routine.exerciseCount),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (isToday) {
                        Text(
                            stringResource(R.string.today_badge).uppercase(),
                            style = MalhouText.Eyebrow,
                            color = MaterialTheme.colorScheme.inversePrimary,
                        )
                    }
                }
                MalhouTextButton(
                    onClick = { actions.onTrain(routine.id) },
                    enabled = routine.exerciseCount > 0,
                    contentPadding = PaddingValues(horizontal = 0.dp),
                ) { Text(stringResource(R.string.routine_train_now)) }
            }
            Column {
                IconButton(onClick = { actions.onMove(routine.id, -1) }, enabled = canUp) {
                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = stringResource(R.string.routine_move_up))
                }
                IconButton(onClick = { actions.onMove(routine.id, 1) }, enabled = canDown) {
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.routine_move_down),
                    )
                }
            }
        }
    }
}

class RoutineEditActions(
    val onUpdate: (RoutineExercise) -> Unit = {},
    val onRemove: (String) -> Unit = {},
    val onLinkNext: (String) -> Unit = {},
    val onUnlink: (String) -> Unit = {},
    val onAdd: () -> Unit = {},
    val onRename: (String) -> Unit = {},
    val onDelete: () -> Unit = {},
    val onTrain: () -> Unit = {},
    val onBack: () -> Unit = {},
)

@Composable
fun RoutineEditScreen(
    letter: String,
    name: String,
    exercises: List<RoutineExercise>,
    actions: RoutineEditActions,
) {
    var menu by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var restFor by remember { mutableStateOf<RoutineExercise?>(null) }
    val ordered = exercises.sortedBy { it.orderIndex }
    val labels = groupLabels(ordered.map { it.asWorkoutRef() })
    if (renaming) {
        NameDialog(
            title = stringResource(R.string.routine_rename),
            label = stringResource(R.string.routine_name_label),
            placeholder = stringResource(R.string.routine_name_hint),
            initial = name,
            onDismiss = { renaming = false },
            onSave = {
                renaming = false
                actions.onRename(it)
            },
        )
    }
    if (deleting) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text(stringResource(R.string.routine_delete)) },
            text = { Text(stringResource(R.string.routine_delete_body)) },
            confirmButton = {
                Button(onClick = {
                    deleting = false
                    actions.onDelete()
                }) { Text(stringResource(R.string.routine_delete)) }
            },
            dismissButton = {
                MalhouTextButton(
                    onClick = { deleting = false },
                ) { Text(stringResource(R.string.cancelar)) }
            },
        )
    }
    restFor?.let { item ->
        RestDialog(
            exerciseName = item.exerciseName,
            initial = item.restSeconds,
            onDismiss = { restFor = null },
            onSave = {
                actions.onUpdate(item.copy(restSeconds = it))
                restFor = null
            },
        )
    }
    Scaffold(
        topBar = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) {
                    MalhouTopBar("$letter · $name", onBack = actions.onBack)
                }
                Box {
                    IconButton(onClick = { menu = true }, modifier = Modifier.padding(top = 4.dp)) {
                        Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.routine_more))
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.routine_rename)) },
                            onClick = {
                                menu = false
                                renaming = true
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.routine_delete)) },
                            onClick = {
                                menu = false
                                deleting = true
                            },
                        )
                    }
                }
            }
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Row(
                    Modifier.navigationBarsPadding().fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MalhouOutlinedButton(
                        onClick = actions.onAdd,
                        modifier = Modifier.weight(1f).height(PrimaryButtonHeight),
                    ) {
                        Text(stringResource(R.string.add_exercise_short), maxLines = 1)
                    }
                    Button(
                        onClick = actions.onTrain,
                        enabled = exercises.isNotEmpty(),
                        modifier = Modifier.weight(1f).height(PrimaryButtonHeight),
                    ) { Text(stringResource(R.string.routine_train_now), maxLines = 1) }
                }
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (ordered.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.routine_edit_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(vertical = 24.dp),
                    )
                }
            }
            items(ordered, key = { it.exerciseId }) { item ->
                RoutineExerciseCard(
                    item = item,
                    groupLabel = labels[item.exerciseId],
                    canLinkNext = item != ordered.last(),
                    onUpdate = actions.onUpdate,
                    onRest = { restFor = item },
                    onLinkNext = { actions.onLinkNext(item.exerciseId) },
                    onUnlink = { actions.onUnlink(item.exerciseId) },
                    onRemove = { actions.onRemove(item.exerciseId) },
                )
            }
        }
    }
}

@Composable
private fun RoutineExerciseCard(
    item: RoutineExercise,
    groupLabel: String?,
    canLinkNext: Boolean,
    onUpdate: (RoutineExercise) -> Unit,
    onRest: () -> Unit,
    onLinkNext: () -> Unit,
    onUnlink: () -> Unit,
    onRemove: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    var loadText by remember(item.exerciseId, item.targetLoadKg) {
        mutableStateOf(item.targetLoadKg?.let { formatKg(it) }.orEmpty())
    }
    val accent = MaterialTheme.colorScheme.primary
    Card(
        border = if (groupLabel != null) BorderStroke(1.dp, accent.copy(alpha = 0.6f)) else null,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (groupLabel != null) {
                    Text(
                        groupLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.background(accent).padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                    Box(Modifier.size(8.dp))
                }
                Text(
                    item.exerciseName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box {
                    IconButton(onClick = { menu = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.routine_more))
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        if (canLinkNext) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.link_next)) }, onClick = {
                                menu = false
                                onLinkNext()
                            })
                        }
                        if (groupLabel != null) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.unlink_group)) }, onClick = {
                                menu = false
                                onUnlink()
                            })
                        }
                        DropdownMenuItem(text = { Text(stringResource(R.string.remove_exercise)) }, onClick = {
                            menu = false
                            onRemove()
                        })
                    }
                }
            }
            Row(
                Modifier.padding(end = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Stepper(
                    label = stringResource(R.string.routine_sets),
                    value = item.targetSets,
                    onChange = { onUpdate(item.copy(targetSets = it.coerceIn(1, RoutineExercise.MAX_SETS))) },
                    modifier = Modifier.weight(1f),
                )
                Stepper(
                    label = stringResource(R.string.routine_reps),
                    value = item.targetReps,
                    onChange = { onUpdate(item.copy(targetReps = it.coerceIn(1, RoutineExercise.MAX_REPS))) },
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = loadText,
                    onValueChange = { text ->
                        loadText = text.take(7)
                        when (val parsed = parseLoad(loadText)) {
                            is LoadParse.Ok -> onUpdate(item.copy(targetLoadKg = parsed.kg))
                            LoadParse.Invalid -> Unit
                        }
                    },
                    label = { Text(stringResource(R.string.routine_load), maxLines = 1) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(0.8f),
                )
            }
            AssistChip(
                onClick = onRest,
                label = { Text(stringResource(R.string.rest_chip, formatRest(item.restSeconds))) },
                leadingIcon = { Icon(Icons.Filled.Timer, contentDescription = null, Modifier.size(18.dp)) },
            )
        }
    }
}

@Composable
private fun Stepper(
    label: String,
    value: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Text(label.uppercase(), style = MalhouText.Eyebrow, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onChange(value - 1) }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Filled.Remove, contentDescription = stringResource(R.string.decrease) + " " + label)
            }
            Text(
                value.toString(),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { onChange(value + 1) }, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.increase) + " " + label)
            }
        }
    }
}

@Composable
fun NameDialog(
    title: String,
    label: String,
    placeholder: String,
    initial: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    help: String? = null,
    extra: (@Composable () -> Unit)? = null,
) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(40) },
                    label = { Text(label) },
                    placeholder = { Text(placeholder) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (help != null) Text(help, style = MaterialTheme.typography.bodyMedium)
                extra?.invoke()
            }
        },
        confirmButton = {
            Button(onClick = { onSave(text) }, enabled = text.isNotBlank()) { Text(stringResource(R.string.salvar)) }
        },
        dismissButton = { MalhouTextButton(onClick = onDismiss) { Text(stringResource(R.string.cancelar)) } },
    )
}

/** Letter of each routine by its place in the list. */
fun lettersFor(ids: List<String>): Map<String, String> =
    ids.mapIndexed { i, id -> id to RoutineRotation.letter(i) }.toMap()

@Composable
fun GymDialog(
    name: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onMachines: () -> Unit,
) {
    NameDialog(
        title = stringResource(R.string.gym_title),
        label = stringResource(R.string.gym_name_label),
        placeholder = stringResource(R.string.gym_name_hint),
        initial = name,
        onDismiss = onDismiss,
        onSave = onSave,
        help = stringResource(R.string.gym_name_help),
        extra = {
            MalhouOutlinedButton(onClick = onMachines, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.gym_check_machines))
            }
        },
    )
}
