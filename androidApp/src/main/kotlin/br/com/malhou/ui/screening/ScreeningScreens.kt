package br.com.malhou.ui.screening

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import br.com.malhou.R
import br.com.malhou.domain.Goal
import br.com.malhou.domain.TrainingLevel
import br.com.malhou.screening.ScreeningPolicy
import br.com.malhou.ui.birthInputToIso
import br.com.malhou.ui.components.MalhouTopBar
import br.com.malhou.ui.components.PrimaryButtonHeight
import br.com.malhou.ui.components.SamuButton
import br.com.malhou.ui.home.label
import br.com.malhou.ui.isoToBirthInput
import br.com.malhou.ui.maskBirthInput

@Composable
fun BirthDateScreen(
    existingIso: String?,
    errorFuture: Boolean,
    onConfirm: (String) -> Unit,
    onSamu: () -> Unit,
) {
    var text by remember(existingIso) { mutableStateOf(existingIso?.let(::isoToBirthInput).orEmpty()) }
    val locked = existingIso != null
    val iso = birthInputToIso(text)
    Scaffold(topBar = { MalhouTopBar(title = "", onSamu = onSamu) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.birth_title), style = MaterialTheme.typography.headlineMedium)
            Text(
                if (locked) stringResource(R.string.birth_locked) else stringResource(R.string.birth_body),
                style = MaterialTheme.typography.bodyLarge,
            )
            OutlinedTextField(
                value = text,
                onValueChange = { if (!locked) text = maskBirthInput(it) },
                modifier = Modifier.fillMaxWidth(),
                readOnly = locked,
                singleLine = true,
                label = { Text(stringResource(R.string.birth_field)) },
                placeholder = { Text(stringResource(R.string.birth_placeholder)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            if (errorFuture) {
                Text(stringResource(R.string.birth_future), color = MaterialTheme.colorScheme.error)
            }
            if (!locked && text.length == 10 && iso == null) {
                Text(stringResource(R.string.birth_invalid), color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = { iso?.let(onConfirm) },
                enabled = iso != null,
                modifier = Modifier.fillMaxWidth().height(PrimaryButtonHeight),
            ) { Text(stringResource(R.string.continuar)) }
        }
    }
}

@Composable
fun TermsScreen(
    onAccept: () -> Unit,
    onSamu: () -> Unit,
) {
    var checked by remember { mutableStateOf(false) }
    ConsentColumn(
        title = stringResource(R.string.terms_title),
        body = stringResource(R.string.terms_body),
        check = stringResource(R.string.terms_check),
        checked = checked,
        onChecked = { checked = it },
        enabled = checked,
        onContinue = onAccept,
        onSamu = onSamu,
    )
}

@Composable
fun HealthConsentScreen(
    onAccept: () -> Unit,
    onBack: () -> Unit,
    onSamu: () -> Unit,
) {
    var checked by remember { mutableStateOf(false) }
    ConsentColumn(
        title = stringResource(R.string.health_title),
        body = stringResource(R.string.health_body),
        check = stringResource(R.string.health_check),
        checked = checked,
        onChecked = { checked = it },
        enabled = checked,
        onContinue = onAccept,
        onBack = onBack,
        onSamu = onSamu,
    )
}

@Composable
fun AiPrefsScreen(
    onSave: (Goal, TrainingLevel, Int) -> Unit,
    onBack: () -> Unit,
    onSamu: () -> Unit,
) {
    var goal by remember { mutableStateOf<Goal?>(null) }
    var level by remember { mutableStateOf<TrainingLevel?>(null) }
    var frequency by remember { mutableStateOf<Int?>(null) }
    Scaffold(topBar = { MalhouTopBar(stringResource(R.string.ai_prefs_title), onBack, onSamu) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.ai_prefs_body), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.profile_goal), style = MaterialTheme.typography.titleSmall)
            ChoiceRow(Goal.entries.map { it to it.label() }, goal) { goal = it }
            Text(stringResource(R.string.profile_level), style = MaterialTheme.typography.titleSmall)
            ChoiceRow(TrainingLevel.entries.map { it to it.label() }, level) { level = it }
            Text(stringResource(R.string.frequency_label), style = MaterialTheme.typography.titleSmall)
            ChoiceRow(listOf(2, 3, 4, 5).map { it to stringResource(R.string.frequency_value, it) }, frequency) {
                frequency = it
            }
            Button(
                onClick = { onSave(goal!!, level!!, frequency!!) },
                enabled = goal != null && level != null && frequency != null,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            ) { Text(stringResource(R.string.continuar)) }
        }
    }
}

@Composable
fun ParqFormScreen(
    answers: List<Boolean?>,
    showSamu: Boolean,
    onAnswer: (Int, Boolean) -> Unit,
    onDismissSamu: () -> Unit,
    onContinue: () -> Unit,
    onBack: () -> Unit,
    onSamu: () -> Unit,
) {
    val context = LocalContext.current
    val complete = answers.none { it == null }
    if (showSamu) {
        AlertDialog(
            onDismissRequest = onDismissSamu,
            title = { Text(stringResource(R.string.samu_title)) },
            text = { Text(stringResource(R.string.parq_samu_body)) },
            confirmButton = {
                SamuButton(
                    onClick = {
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:192")))
                    },
                    large = true,
                )
            },
            dismissButton = {
                OutlinedButton(onClick = onDismissSamu) { Text(stringResource(R.string.parq_samu_continue)) }
            },
        )
    }
    QuestionList(
        title = ScreeningPolicy.PARQ_TITLE,
        intro = ScreeningPolicy.PARQ_PREAMBLE,
        questions = ScreeningPolicy.parqQuestions,
        answers = answers,
        onAnswer = onAnswer,
        continueLabel =
            if (complete) {
                stringResource(R.string.continuar)
            } else {
                stringResource(R.string.parq_pending)
            },
        continueEnabled = complete,
        onContinue = onContinue,
        onBack = onBack,
        onSamu = onSamu,
    )
}

@Composable
fun ExtraQuestionsScreen(
    answers: List<Boolean?>,
    onAnswer: (Int, Boolean) -> Unit,
    onContinue: () -> Unit,
    onBack: () -> Unit,
    onSamu: () -> Unit,
) {
    val complete = answers.none { it == null }
    QuestionList(
        title = stringResource(R.string.extras_title),
        intro = stringResource(R.string.extras_body),
        questions = ScreeningPolicy.extraQuestions,
        answers = answers,
        onAnswer = onAnswer,
        continueLabel = stringResource(R.string.continuar),
        continueEnabled = complete,
        onContinue = onContinue,
        onBack = onBack,
        onSamu = onSamu,
    )
}

@Composable
fun TermoScreen(
    name: String,
    checked: Boolean,
    nameError: Boolean,
    onName: (String) -> Unit,
    onChecked: (Boolean) -> Unit,
    onAccept: () -> Unit,
    onBack: () -> Unit,
    onSamu: () -> Unit,
) {
    val ready = checked && ScreeningPolicy.isAcceptableTypedName(name)
    Scaffold(topBar = { MalhouTopBar(stringResource(R.string.termo_title), onBack, onSamu) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                ScreeningPolicy.termoText,
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedTextField(
                value = name,
                onValueChange = onName,
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.termo_name)) },
                singleLine = true,
                isError = nameError,
                supportingText =
                    if (nameError) {
                        { Text(stringResource(R.string.termo_name_error)) }
                    } else {
                        null
                    },
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = checked, onCheckedChange = onChecked)
                Text(stringResource(R.string.termo_check), style = MaterialTheme.typography.bodyMedium)
            }
            Button(onClick = onAccept, enabled = ready, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.termo_accept))
            }
        }
    }
}

@Composable
fun BlockedScreen(onSamu: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        SamuButton(onClick = onSamu)
        Column(verticalArrangement = Arrangement.Center, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.blocked_title), style = MaterialTheme.typography.headlineMedium)
            Text(
                stringResource(R.string.blocked_body),
                modifier = Modifier.padding(top = 12.dp),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

@Composable
private fun ConsentColumn(
    title: String,
    body: String,
    check: String,
    checked: Boolean,
    onChecked: (Boolean) -> Unit,
    enabled: Boolean,
    onContinue: () -> Unit,
    onSamu: () -> Unit,
    onBack: (() -> Unit)? = null,
) {
    Scaffold(topBar = { MalhouTopBar(title, onBack, onSamu) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                body,
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                style = MaterialTheme.typography.bodyLarge,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = checked, onCheckedChange = onChecked)
                Text(check, style = MaterialTheme.typography.bodyMedium)
            }
            Button(
                onClick = onContinue,
                enabled = enabled,
                modifier = Modifier.fillMaxWidth().height(PrimaryButtonHeight),
            ) { Text(stringResource(R.string.continuar)) }
        }
    }
}

@Composable
private fun <T> ChoiceRow(
    options: List<Pair<T, String>>,
    selected: T?,
    onSelect: (T) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        options.forEach { (value, label) ->
            FilterChip(
                selected = selected == value,
                onClick = { onSelect(value) },
                label = { Text(label) },
            )
        }
    }
}

@Composable
private fun QuestionList(
    title: String,
    intro: String,
    questions: List<String>,
    answers: List<Boolean?>,
    onAnswer: (Int, Boolean) -> Unit,
    continueLabel: String,
    continueEnabled: Boolean,
    onContinue: () -> Unit,
    onBack: () -> Unit,
    onSamu: () -> Unit,
) {
    Scaffold(topBar = { MalhouTopBar(title, onBack, onSamu) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
        ) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(intro, style = MaterialTheme.typography.bodyMedium)
                questions.forEachIndexed { index, question ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${index + 1}) $question", style = MaterialTheme.typography.bodyLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = answers.getOrNull(index) == true,
                                onClick = { onAnswer(index, true) },
                                label = { Text(stringResource(R.string.sim)) },
                            )
                            FilterChip(
                                selected = answers.getOrNull(index) == false,
                                onClick = { onAnswer(index, false) },
                                label = { Text(stringResource(R.string.nao)) },
                            )
                        }
                    }
                }
            }
            Button(
                onClick = onContinue,
                enabled = continueEnabled,
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp).height(PrimaryButtonHeight),
            ) { Text(continueLabel) }
        }
    }
}
