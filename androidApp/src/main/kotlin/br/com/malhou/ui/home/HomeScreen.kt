package br.com.malhou.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.malhou.R
import br.com.malhou.domain.Goal
import br.com.malhou.domain.TrainingLevel
import br.com.malhou.domain.TrainingProfile

@Composable
fun HomeScreen(
    gymName: String,
    goal: Goal,
    level: TrainingLevel,
    profile: TrainingProfile,
    machineCount: Int,
    aiAllowed: Boolean,
    onLog: () -> Unit,
    onSuggest: () -> Unit,
    onMachines: () -> Unit,
    onHistory: () -> Unit,
    onProfile: () -> Unit,
) {
    LazyColumn(
        Modifier.fillMaxSize().safeDrawingPadding(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                stringResource(R.string.app_name),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(gymName, style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.home_heading), style = MaterialTheme.typography.bodyLarge)
        }
        item {
            Text(
                "${goal.label()} · ${level.label()} · ${profile.label()}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!aiAllowed) {
            item {
                Text(stringResource(R.string.age70_note), style = MaterialTheme.typography.bodyMedium)
            }
        }
        item {
            Card(
                onClick = onLog,
                colors =
                    CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text(stringResource(R.string.home_log), style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.home_log_sub))
                }
            }
        }
        item {
            Card(onClick = { if (aiAllowed) onSuggest() }, enabled = aiAllowed) {
                Column(Modifier.padding(20.dp)) {
                    Text(stringResource(R.string.home_suggest), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(if (aiAllowed) R.string.home_suggest_sub else R.string.home_suggest_off),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SmallNavCard(
                    stringResource(R.string.home_machines),
                    stringResource(R.string.machines_marked, machineCount),
                    Modifier.weight(1f),
                    onMachines,
                )
                SmallNavCard(stringResource(R.string.home_history), "", Modifier.weight(1f), onHistory)
            }
        }
        item {
            Card(onClick = onProfile, modifier = Modifier.fillMaxWidth()) {
                Text(
                    stringResource(R.string.home_profile),
                    modifier = Modifier.padding(20.dp),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}

@Composable
private fun SmallNavCard(
    title: String,
    subtitle: String,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    Card(onClick = onClick, modifier = modifier) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (subtitle.isNotEmpty()) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium)
            }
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
