package br.com.malhou.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.malhou.R
import br.com.malhou.domain.Goal
import br.com.malhou.domain.TrainingLevel
import br.com.malhou.domain.TrainingProfile
import br.com.malhou.ui.components.MalhouBottomBar
import br.com.malhou.ui.components.MalhouOutlinedButton
import br.com.malhou.ui.components.MalhouTextButton
import br.com.malhou.ui.components.MalhouTopBar
import br.com.malhou.ui.formatIsoDate
import br.com.malhou.ui.home.label

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen(
    birthDateIso: String?,
    goal: Goal,
    level: TrainingLevel,
    profile: TrainingProfile?,
    frequencyPerWeek: Int? = null,
    aiPrefsSet: Boolean = true,
    onGoal: (Goal) -> Unit,
    onLevel: (TrainingLevel) -> Unit,
    onBack: () -> Unit,
    onTab: ((String) -> Unit)? = null,
    onLicenses: () -> Unit = {},
    onMachines: () -> Unit = {},
) {
    Scaffold(
        topBar = { MalhouTopBar(stringResource(R.string.profile_title), onBack = onBack) },
        bottomBar = { if (onTab != null) MalhouBottomBar("profile", onTab) },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            MalhouOutlinedButton(onClick = onMachines, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.profile_gym_machines))
            }
            Text(
                stringResource(R.string.profile_gym_machines_sub),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(stringResource(R.string.profile_birth), style = MaterialTheme.typography.labelLarge)
            Text(birthDateIso?.let(::formatIsoDate) ?: "—", style = MaterialTheme.typography.titleMedium)
            if (profile != null) {
                Text(profile.label(), style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.profile_beginner_note), style = MaterialTheme.typography.bodyMedium)
            }
            if (!aiPrefsSet) {
                Text(stringResource(R.string.ai_prefs_body), style = MaterialTheme.typography.bodyMedium)
            } else {
                if (frequencyPerWeek != null) {
                    Text(
                        stringResource(R.string.frequency_value, frequencyPerWeek),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                Text(stringResource(R.string.profile_goal), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Goal.entries.forEach { item ->
                        ChoiceButton(item.label(), item == goal) { onGoal(item) }
                    }
                }
                Text(stringResource(R.string.profile_level), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TrainingLevel.entries.forEach { item ->
                        ChoiceButton(item.label(), item == level) { onLevel(item) }
                    }
                }
            }
            MalhouTextButton(onClick = onLicenses) { Text(stringResource(R.string.licenses_open)) }
        }
    }
}

@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val text =
        remember {
            listOf(
                "anton-OFL.txt",
                "barlow-condensed-OFL.txt",
                "inter-OFL.txt",
            ).joinToString(separator = "\n\n") { name ->
                context.assets.open("licenses/$name").bufferedReader().use { it.readText() }
            }
        }
    Scaffold(topBar = { MalhouTopBar(stringResource(R.string.licenses_title), onBack = onBack) }) { padding ->
        Text(
            text,
            modifier =
                Modifier
                    .padding(padding)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun ChoiceButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    if (selected) {
        Button(onClick = onClick) { Text(label) }
    } else {
        MalhouOutlinedButton(onClick = onClick) { Text(label) }
    }
}
