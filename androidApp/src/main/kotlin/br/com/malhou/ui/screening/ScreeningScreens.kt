package br.com.malhou.ui.screening

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.malhou.R
import br.com.malhou.screening.ScreeningPolicy
import br.com.malhou.ui.formatIsoDate
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BirthDateScreen(
    existingIso: String?,
    errorFuture: Boolean,
    onConfirm: (String) -> Unit,
) {
    var showPicker by remember { mutableStateOf(false) }
    var selectedIso by remember { mutableStateOf(existingIso) }
    val year = LocalDate.now().year
    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(R.string.birth_title), style = MaterialTheme.typography.headlineMedium)
        Text(
            if (existingIso == null) stringResource(R.string.birth_body) else stringResource(R.string.birth_locked),
            style = MaterialTheme.typography.bodyLarge,
        )
        if (selectedIso != null) {
            Text(formatIsoDate(selectedIso!!), style = MaterialTheme.typography.titleLarge)
        }
        if (existingIso == null) {
            OutlinedButton(onClick = { showPicker = true }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.birth_pick))
            }
        }
        if (errorFuture) {
            Text(stringResource(R.string.birth_future), color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.weight(1f))
        Button(
            onClick = { selectedIso?.let(onConfirm) },
            enabled = selectedIso != null,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.continuar)) }
    }
    if (showPicker) {
        val state = rememberDatePickerState(yearRange = IntRange(1920, year))
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        selectedIso = ScreeningPolicy.utcMillisToDate(millis).toString()
                    }
                    showPicker = false
                }) { Text(stringResource(R.string.confirmar)) }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text(stringResource(R.string.cancelar)) }
            },
        ) {
            DatePicker(state = state)
        }
    }
}

@Composable
fun ParqScreen(
    index: Int,
    onAnswer: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val questions = stringArrayResource(R.array.parq_questions)
    BackHandler(onBack = onBack)
    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            stringResource(R.string.progress_count, index + 1, questions.size),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(stringResource(R.string.parq_title), style = MaterialTheme.typography.headlineMedium)
        if (index == 0) {
            Text(stringResource(R.string.parq_intro), style = MaterialTheme.typography.bodyMedium)
        }
        if (index >= 7) {
            Text(stringResource(R.string.parq_extra), style = MaterialTheme.typography.labelLarge)
        }
        Text(questions[index], style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = { onAnswer(false) }, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.nao))
            }
            Button(onClick = { onAnswer(true) }, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.sim))
            }
        }
    }
}

@Composable
fun TermoScreen(
    name: String,
    checked: Boolean,
    nameError: Boolean,
    onName: (String) -> Unit,
    onChecked: (Boolean) -> Unit,
    onAccept: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .imePadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(R.string.termo_title), style = MaterialTheme.typography.headlineMedium)
        Text(
            ScreeningPolicy.termoText,
            modifier =
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
            style = MaterialTheme.typography.bodyMedium,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = checked, onCheckedChange = onChecked)
            Text(stringResource(R.string.termo_check))
        }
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
        Button(
            onClick = onAccept,
            enabled = checked && ScreeningPolicy.isAcceptableTypedName(name),
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.termo_accept)) }
    }
}

@Composable
fun BlockedScreen() {
    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(R.string.blocked_title), style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.blocked_body), style = MaterialTheme.typography.bodyLarge)
    }
}
