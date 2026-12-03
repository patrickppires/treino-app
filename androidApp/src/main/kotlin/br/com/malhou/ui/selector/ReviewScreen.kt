package br.com.malhou.ui.selector

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.malhou.R
import br.com.malhou.domain.Machine

private val groupOrder =
    listOf(
        "Peito",
        "Costas",
        "Ombros",
        "Braços",
        "Pernas",
        "Glúteos e panturrilha",
        "Core e lombar",
        "Cardio",
        "Peso livre e bancos",
        "Funcional",
    )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReviewScreen(
    machines: List<Machine>,
    choices: Map<String, Boolean>,
    onToggle: (String, Boolean) -> Unit,
    onConfirm: (markRest: Boolean) -> Unit,
    onBack: () -> Unit,
    onSamu: () -> Unit = {},
) {
    val tenho = choices.values.count { it }
    val nao = choices.values.count { !it }
    val pending = machines.count { it.id !in choices }
    var askRest by remember { mutableStateOf(false) }
    val grouped =
        machines.groupBy { it.grupoSeletor }.entries.sortedBy { (name, _) ->
            val index = groupOrder.indexOf(name)
            if (index < 0) groupOrder.size else index
        }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.review_title)) },
                navigationIcon = {
                    TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
                },
                actions = {
                    Button(
                        onClick = onSamu,
                        colors =
                            ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError,
                            ),
                    ) { Text(stringResource(R.string.samu_chip)) }
                },
            )
        },
        bottomBar = {
            Column(
                Modifier.navigationBarsPadding().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (pending > 0) {
                    TextButton(onClick = { askRest = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.marcar_restante))
                    }
                }
                Button(
                    onClick = { if (pending > 0) askRest = true else onConfirm(false) },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.concluir)) }
            }
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Text(
                    stringResource(R.string.review_summary, tenho, nao, pending),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            grouped.forEach { (group, rows) ->
                item {
                    Text(
                        group,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
                items(rows, key = { it.id }) { machine ->
                    val has = choices[machine.id]
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(machine.nome, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                when (has) {
                                    true -> stringResource(R.string.tenho)
                                    false -> stringResource(R.string.nao_tenho)
                                    null -> stringResource(R.string.falta_decidir)
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = has == true,
                            onCheckedChange = { onToggle(machine.id, it) },
                        )
                    }
                }
            }
        }
    }
    if (askRest) {
        AlertDialog(
            onDismissRequest = { askRest = false },
            title = { Text(stringResource(R.string.confirm_rest_title)) },
            text = { Text(stringResource(R.string.confirm_rest_body)) },
            confirmButton = {
                TextButton(onClick = {
                    askRest = false
                    onConfirm(true)
                }) { Text(stringResource(R.string.confirmar)) }
            },
            dismissButton = {
                TextButton(onClick = { askRest = false }) { Text(stringResource(R.string.cancelar)) }
            },
        )
    }
}
