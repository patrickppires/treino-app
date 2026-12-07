package br.com.malhou.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.malhou.R
import br.com.malhou.domain.Goal
import br.com.malhou.domain.TrainingLevel
import br.com.malhou.domain.TrainingProfile
import br.com.malhou.ui.components.AiTag
import br.com.malhou.ui.components.LastRecordCard
import br.com.malhou.ui.components.MalhouTextButton
import br.com.malhou.ui.components.PlateCta
import br.com.malhou.ui.components.ZebraStripe
import br.com.malhou.ui.components.rubberFloor
import br.com.malhou.ui.formatEpoch
import br.com.malhou.ui.theme.MalhouText
import br.com.malhou.ui.theme.Space

data class HomeRecord(
    val id: String,
    val startedAtEpochMs: Long,
    val setCount: Int,
    val exerciseCount: Int,
    val active: Boolean,
    val routineName: String? = null,
)

/** A routine as the Home shows it: its letter in the rotation and its name. */
data class HomeRoutine(
    val id: String,
    val letter: String,
    val name: String,
    val exerciseCount: Int,
)

/** Everything the Home can ask the app to do. */
class HomeActions(
    val onStartRoutine: (String) -> Unit = {},
    val onFreeWorkout: () -> Unit = {},
    val onContinue: (String) -> Unit = {},
    val onRoutines: () -> Unit = {},
    val onGym: () -> Unit = {},
    val onHistory: () -> Unit = {},
    val onProfile: () -> Unit = {},
    val onSuggest: () -> Unit = {},
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    greeting: String,
    dateLabel: String,
    gymName: String,
    active: HomeRecord?,
    today: HomeRoutine?,
    sequence: List<HomeRoutine>,
    last: HomeRecord?,
    aiAllowed: Boolean,
    actions: HomeActions,
) {
    // Sem menu inferior: o treino do dia é o centro; histórico e perfil ficam no topo.
    Column(Modifier.fillMaxSize().rubberFloor().statusBarsPadding()) {
        ZebraStripe()
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = Space.screen)
                .padding(top = Space.s, bottom = Space.l),
            verticalArrangement = Arrangement.spacedBy(Space.l),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                GymChip(gymName, actions.onGym, Modifier.weight(1f, fill = false))
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End) {
                    IconButton(onClick = actions.onHistory) {
                        Icon(Icons.Filled.History, contentDescription = stringResource(R.string.nav_history))
                    }
                    IconButton(onClick = actions.onProfile) {
                        Icon(Icons.Filled.Person, contentDescription = stringResource(R.string.nav_profile))
                    }
                }
            }
            Column {
                Text(
                    dateLabel.uppercase(),
                    style = MalhouText.Eyebrow,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    greeting.uppercase(),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            when {
                active != null ->
                    PlateCta(
                        kicker = active.routineName ?: stringResource(R.string.home_kicker_active),
                        title = stringResource(R.string.home_continue),
                        subtitle = stringResource(R.string.history_sets, active.setCount, active.exerciseCount),
                        letter = "T",
                        onClick = { actions.onContinue(active.id) },
                    )
                today != null ->
                    PlateCta(
                        kicker = stringResource(R.string.home_kicker_today, today.letter),
                        title = today.name,
                        subtitle = stringResource(R.string.home_start_routine_sub, today.exerciseCount),
                        letter = today.letter,
                        onClick = { actions.onStartRoutine(today.id) },
                    )
                else ->
                    PlateCta(
                        kicker = stringResource(R.string.home_kicker_first),
                        title = stringResource(R.string.home_first_routine),
                        subtitle = stringResource(R.string.home_first_routine_sub),
                        letter = "A",
                        onClick = actions.onRoutines,
                    )
            }
            if (sequence.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(Space.s)) {
                    Text(
                        stringResource(R.string.home_sequence).uppercase(),
                        style = MalhouText.Eyebrow,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        sequence.forEachIndexed { index, routine ->
                            SequenceItem(routine, isToday = index == 0 && active == null)
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                MalhouTextButton(onClick = actions.onRoutines, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.home_change_routine), maxLines = 2)
                }
                if (active == null) {
                    MalhouTextButton(onClick = actions.onFreeWorkout, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.home_free_workout), maxLines = 2)
                    }
                }
            }
            if (last != null) {
                LastRecordCard(
                    eyebrow = stringResource(R.string.home_last),
                    value = last.setCount.toString(),
                    unit = stringResource(R.string.home_sets_unit),
                    detail =
                        listOfNotNull(
                            last.routineName,
                            formatEpoch(last.startedAtEpochMs),
                            stringResource(R.string.history_sets, last.setCount, last.exerciseCount),
                        ),
                )
            }
            if (aiAllowed) {
                AiTag(onClick = actions.onSuggest)
            } else {
                Text(stringResource(R.string.age70_note), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun GymChip(
    name: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp)
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            Icons.Filled.Place,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.tertiary,
            modifier = Modifier.size(16.dp),
        )
        Text(
            name,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 200.dp),
        )
    }
}

@Composable
private fun SequenceItem(
    routine: HomeRoutine,
    isToday: Boolean,
) {
    val color = if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
    Row(
        Modifier
            .border(BorderStroke(if (isToday) 2.dp else 1.dp, color))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(routine.letter, style = MaterialTheme.typography.titleMedium)
        Text(
            routine.name,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 140.dp),
        )
        if (isToday) {
            Text(
                stringResource(R.string.today_badge).uppercase(),
                style = MalhouText.Eyebrow,
                color = MaterialTheme.colorScheme.inversePrimary,
            )
        }
    }
}

@Composable
fun Goal.label(): String =
    when (this) {
        Goal.HIPERTROFIA -> stringResource(R.string.goal_hipertrofia)
        Goal.FORCA -> stringResource(R.string.goal_forca)
        Goal.EMAGRECIMENTO -> stringResource(R.string.goal_emagrecimento)
        Goal.SAUDE -> stringResource(R.string.goal_saude)
    }

@Composable
fun TrainingLevel.label(): String =
    when (this) {
        TrainingLevel.INICIANTE -> stringResource(R.string.level_iniciante)
        TrainingLevel.INTERMEDIARIO -> stringResource(R.string.level_intermediario)
        TrainingLevel.AVANCADO -> stringResource(R.string.level_avancado)
    }

@Composable
fun TrainingProfile.label(): String =
    when (this) {
        TrainingProfile.CONSERVADOR -> stringResource(R.string.profile_conservative)
        TrainingProfile.NORMAL -> stringResource(R.string.profile_normal)
    }
