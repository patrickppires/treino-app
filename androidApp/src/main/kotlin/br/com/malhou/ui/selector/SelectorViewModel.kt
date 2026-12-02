package br.com.malhou.ui.selector

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.com.malhou.data.MalhouRepository
import br.com.malhou.domain.Machine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SelectorUiState(
    val pending: List<Machine>,
    val choices: Map<String, Boolean>,
    val decided: Int,
    val total: Int,
    val canUndo: Boolean,
)

class SelectorViewModel(private val repo: MalhouRepository) : ViewModel() {
    private val machines = repo.catalog.orderedMachines
    private val undoStack = ArrayDeque<String>()
    private val frontId = MutableStateFlow<String?>(null)
    private val undoVersion = MutableStateFlow(0)
    private val choiceMap =
        repo.observeChoices()
            .map { choices -> choices.associate { it.machineId to it.hasMachine } }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())
    private val choicesReady =
        repo.observeChoices()
            .map { true }
            .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val ui: StateFlow<SelectorUiState?> =
        combine(choiceMap, choicesReady, frontId, undoVersion) { map, ready, front, _ ->
            if (!ready) {
                null
            } else {
                val undecided = machines.filter { it.id !in map }
                val head = undecided.find { it.id == front }
                val pending = if (head == null) undecided else listOf(head) + undecided.filter { it.id != head.id }
                SelectorUiState(
                    pending = pending,
                    choices = map,
                    decided = map.size,
                    total = machines.size,
                    canUndo = undoStack.isNotEmpty(),
                )
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun decide(
        machine: Machine,
        hasMachine: Boolean,
    ) {
        if (machine.id in undoStack) return
        undoStack.addLast(machine.id)
        undoVersion.value += 1
        frontId.value = null
        viewModelScope.launch { repo.setChoice(machine.id, hasMachine) }
    }

    fun undo() {
        val id = undoStack.removeLastOrNull() ?: return
        undoVersion.value += 1
        frontId.value = id
        viewModelScope.launch { repo.clearChoice(id) }
    }

    fun setChoice(
        machineId: String,
        hasMachine: Boolean,
    ) {
        viewModelScope.launch { repo.setChoice(machineId, hasMachine) }
    }

    suspend fun confirm(markRest: Boolean) {
        if (markRest) repo.markUndecidedAbsent(machines.map { it.id })
        repo.confirmSelector()
    }
}
