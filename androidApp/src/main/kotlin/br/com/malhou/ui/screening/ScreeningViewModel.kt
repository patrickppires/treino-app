package br.com.malhou.ui.screening

import androidx.lifecycle.ViewModel
import br.com.malhou.data.GateState
import br.com.malhou.data.MalhouRepository
import br.com.malhou.domain.ScreeningAnswers
import br.com.malhou.screening.ScreeningPolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate

enum class ScreeningNext {
    STAY,
    TERMO,
    SAVE,
}

class ScreeningViewModel(private val repo: MalhouRepository) : ViewModel() {
    val step = MutableStateFlow(0)
    val responses = MutableStateFlow(List<Boolean?>(ScreeningAnswers.COUNT) { null })
    val name = MutableStateFlow("")
    val checked = MutableStateFlow(false)
    val nameError = MutableStateFlow(false)
    val ready = MutableStateFlow(false)
    private val gate = MutableStateFlow<GateState?>(null)

    suspend fun prepare() {
        gate.value = repo.snapshot()
        ready.value = true
    }

    fun answer(yes: Boolean): ScreeningNext {
        if (!ready.value) return ScreeningNext.STAY
        val updated = responses.value.toMutableList()
        updated[step.value] = yes
        responses.value = updated
        if (step.value < ScreeningAnswers.COUNT - 1) {
            step.value += 1
            return ScreeningNext.STAY
        }
        val assessment = assessment(termoAccepted = false, typedName = null) ?: return ScreeningNext.STAY
        return if (assessment.requiresTermo) ScreeningNext.TERMO else ScreeningNext.SAVE
    }

    fun back(): Boolean {
        if (step.value == 0) return false
        step.value -= 1
        return true
    }

    fun updateName(value: String) {
        name.value = value
        nameError.value = false
    }

    fun updateChecked(value: Boolean) {
        checked.value = value
    }

    suspend fun saveWithoutTermo() {
        val flags = responses.value.mapNotNull { it }
        if (flags.size != ScreeningAnswers.COUNT) return
        repo.appendScreening(ScreeningAnswers.fromFlags(flags), termoAccepted = false, typedName = null)
        reset()
    }

    suspend fun acceptTermo(): Boolean {
        val trimmed = name.value.trim()
        if (!checked.value || !ScreeningPolicy.isAcceptableTypedName(trimmed)) {
            nameError.value = !ScreeningPolicy.isAcceptableTypedName(trimmed)
            return false
        }
        val flags = responses.value.mapNotNull { it }
        if (flags.size != ScreeningAnswers.COUNT) return false
        repo.appendScreening(ScreeningAnswers.fromFlags(flags), termoAccepted = true, typedName = trimmed)
        reset()
        return true
    }

    private fun assessment(
        termoAccepted: Boolean,
        typedName: String?,
    ) = gate.value?.let { state ->
        val birth = state.birthDateIso ?: return@let null
        val flags = responses.value.mapNotNull { it }
        if (flags.size != ScreeningAnswers.COUNT) return@let null
        ScreeningPolicy.assess(
            birthDate = LocalDate.parse(birth),
            today = state.today,
            answers = ScreeningAnswers.fromFlags(flags),
            level = state.level,
            termoAccepted = termoAccepted,
            termoTypedName = typedName,
        )
    }

    private fun reset() {
        step.value = 0
        responses.value = List(ScreeningAnswers.COUNT) { null }
        name.value = ""
        checked.value = false
        nameError.value = false
    }
}
