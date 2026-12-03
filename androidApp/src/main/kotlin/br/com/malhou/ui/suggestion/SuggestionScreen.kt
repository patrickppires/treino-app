package br.com.malhou.ui.suggestion

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.malhou.R
import br.com.malhou.domain.TrainingProfile
import br.com.malhou.rules.CandidateWorkout
import br.com.malhou.rules.SessionTemplates
import br.com.malhou.ui.components.ConservadorBadge
import br.com.malhou.ui.components.MalhouTopBar
import br.com.malhou.ui.home.label

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuggestionScreen(
    workout: CandidateWorkout?,
    exerciseNames: Map<String, String>,
    onBack: () -> Unit,
    onSamu: () -> Unit,
) {
    Scaffold(
        topBar = {
            MalhouTopBar(stringResource(R.string.suggestion_title), onBack = onBack, onSamu = onSamu)
        },
    ) { padding ->
        if (workout == null) {
            Text(stringResource(R.string.home_suggest_off), modifier = Modifier.padding(padding).padding(20.dp))
            return@Scaffold
        }
        val titles = SessionTemplates.forGoal(workout.goal).associate { it.id to it.titlePt }
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                if (workout.profile == TrainingProfile.CONSERVADOR) {
                    ConservadorBadge()
                    Text(stringResource(R.string.conservative_note), style = MaterialTheme.typography.bodyMedium)
                } else {
                    Text(workout.profile.label(), style = MaterialTheme.typography.titleMedium)
                }
                Text(stringResource(R.string.content_version, workout.contentVersion))
                Text(stringResource(R.string.suggestion_banner), style = MaterialTheme.typography.bodyMedium)
            }
            if (workout.exercises.isEmpty()) {
                item { Text(stringResource(R.string.suggestion_empty)) }
            }
            items(workout.exercises, key = { it.slotId + it.exerciseId }) { item ->
                Card {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(titles[item.slotId] ?: item.slotId, style = MaterialTheme.typography.labelLarge)
                        Text(item.exerciseName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            stringResource(
                                R.string.suggestion_dose,
                                item.setsMin,
                                item.setsMax,
                                item.repsMin,
                                item.repsMax,
                                item.rirMin,
                                item.restSecondsMin,
                                item.restSecondsMax,
                            ),
                        )
                        Text(stringResource(R.string.recommended_sets, item.recommendedSets))
                        val origin = item.substitutedFromId
                        if (origin != null) {
                            Text(stringResource(R.string.suggestion_sub, exerciseNames[origin] ?: origin))
                        }
                    }
                }
            }
            if (workout.uncoveredSlotIds.isNotEmpty()) {
                item {
                    val names = workout.uncoveredSlotIds.joinToString { titles[it] ?: it }
                    Text(stringResource(R.string.suggestion_gaps, names))
                }
            }
        }
    }
}
