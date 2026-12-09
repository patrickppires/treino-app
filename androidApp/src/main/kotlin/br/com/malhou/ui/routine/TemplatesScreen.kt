package br.com.malhou.ui.routine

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.malhou.R
import br.com.malhou.domain.TrainingLevel
import br.com.malhou.routine.RoutineRotation
import br.com.malhou.routine.RoutineTemplates
import br.com.malhou.routine.TemplateAudience
import br.com.malhou.routine.WorkoutTemplate
import br.com.malhou.ui.components.MalhouOutlinedButton
import br.com.malhou.ui.components.MalhouTextButton
import br.com.malhou.ui.components.MalhouTopBar
import br.com.malhou.ui.components.PrimaryButtonHeight
import br.com.malhou.ui.home.label
import br.com.malhou.ui.theme.MalhouText
import br.com.malhou.ui.workout.formatRest

/** Pick audience, level and days; preview the routines; apply them as the user's fichas. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TemplatesScreen(
    initialLevel: TrainingLevel,
    initialDays: Int,
    hasRoutines: Boolean,
    exerciseNames: Map<String, String>,
    onApply: (WorkoutTemplate, replace: Boolean) -> Unit,
    onBack: () -> Unit,
    initialAudience: TemplateAudience = TemplateAudience.MALE,
) {
    var audience by rememberSaveable { mutableStateOf(initialAudience) }
    var level by rememberSaveable { mutableStateOf(initialLevel) }
    var days by rememberSaveable { mutableStateOf(initialDays.coerceIn(RoutineTemplates.DAYS)) }
    var asking by remember { mutableStateOf(false) }
    val template = RoutineTemplates.find(audience, level, days)
    if (asking) {
        AlertDialog(
            onDismissRequest = { asking = false },
            title = { Text(stringResource(R.string.templates_replace_title)) },
            text = { Text(stringResource(R.string.templates_replace_body)) },
            confirmButton = {
                Button(onClick = {
                    asking = false
                    onApply(template, true)
                }) { Text(stringResource(R.string.templates_replace)) }
            },
            dismissButton = {
                Row {
                    MalhouTextButton(onClick = { asking = false }) { Text(stringResource(R.string.cancelar)) }
                    MalhouOutlinedButton(onClick = {
                        asking = false
                        onApply(template, false)
                    }) { Text(stringResource(R.string.templates_add)) }
                }
            },
        )
    }
    Scaffold(
        topBar = { MalhouTopBar(stringResource(R.string.templates_title), onBack = onBack) },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Button(
                    onClick = { if (hasRoutines) asking = true else onApply(template, false) },
                    modifier =
                        Modifier.navigationBarsPadding().fillMaxWidth().padding(
                            16.dp,
                        ).height(PrimaryButtonHeight),
                ) { Text(stringResource(R.string.templates_use)) }
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Label(stringResource(R.string.templates_audience))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(audience == TemplateAudience.MALE, {
                            audience = TemplateAudience.MALE
                        }, { Text(stringResource(R.string.templates_male)) })
                        FilterChip(audience == TemplateAudience.FEMALE, {
                            audience = TemplateAudience.FEMALE
                        }, { Text(stringResource(R.string.templates_female)) })
                    }
                    Label(stringResource(R.string.templates_level))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TrainingLevel.entries.forEach { option ->
                            FilterChip(level == option, { level = option }, { Text(option.label()) })
                        }
                    }
                    Label(stringResource(R.string.templates_days))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        RoutineTemplates.DAYS.forEach { option ->
                            FilterChip(
                                days == option,
                                { days = option },
                                { Text(stringResource(R.string.templates_days_n, option)) },
                            )
                        }
                    }
                    Text(
                        stringResource(R.string.templates_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            itemsIndexed(template.routines) { index, routine ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row {
                            Text(
                                RoutineRotation.letter(index),
                                style = MaterialTheme.typography.headlineSmall,
                                modifier = Modifier.widthIn(min = 32.dp),
                            )
                            Text(
                                routine.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }
                        var linked = false
                        routine.items.forEach { item ->
                            val inBiset = item.linkWithNext || linked
                            linked = item.linkWithNext
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    stringResource(R.string.templates_item, item.sets, item.reps),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.inversePrimary,
                                    modifier = Modifier.widthIn(min = 56.dp),
                                )
                                Text(
                                    exerciseNames[item.exerciseId] ?: item.exerciseId,
                                    style = MaterialTheme.typography.bodyMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    if (inBiset) {
                                        stringResource(
                                            R.string.templates_biset,
                                        )
                                    } else {
                                        formatRest(item.restSeconds)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color =
                                        MaterialTheme.colorScheme.run { if (inBiset) tertiary else onSurfaceVariant },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(
        text.uppercase(),
        style = MalhouText.Eyebrow,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp),
    )
}
