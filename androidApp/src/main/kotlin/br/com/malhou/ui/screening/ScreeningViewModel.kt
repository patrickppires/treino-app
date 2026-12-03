package br.com.malhou.ui.screening

import androidx.lifecycle.ViewModel
import br.com.malhou.data.MalhouRepository
import br.com.malhou.domain.ScreeningAnswers
import br.com.malhou.screening.ScreeningPolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.datetime.LocalDate

class ScreeningViewModel(private val repo: MalhouRepository) : ViewModel() {
    val parq = MutableStateFlow(List<Boolean?>(ScreeningPolicy.PARQ_COUNT) { null })
    val extras = MutableStateFlow(List<Boolean?>(ScreeningPolicy.EXTRA_COUNT) { null })
    val name = MutableStateFlow("")
    val checked = MutableStateFlow(false)
    val nameError = MutableStateFlow(false)
    val samuPrompt = MutableStateFlow(false)

    suspend fun prepare() {
        val gate = repo.snapshot()
        if (name.value.isBlank()) {
            name.value = gate.displayName.orEmpty()
        }
    }

    fun setParq(
        index: Int,
        yes: Boolean,
    ) {
        val updated = parq.value.toMutableList()
        updated[index] = yes
        parq.value = updated
        if (yes && index in 1..3) samuPrompt.value = true
    }

    fun dismissSamuPrompt() {
        samuPrompt.value = false
    }

    fun setExtra(
        index: Int,
        yes: Boolean,
    ) {
        val updated = extras.value.toMutableList()
        updated[index] = yes
        extras.value = updated
    }

    fun parqComplete(): Boolean = parq.value.none { it == null }

    fun extrasComplete(): Boolean = extras.value.none { it == null }

    fun answers(): ScreeningAnswers? {
        val flags = (parq.value + extras.value).map { it ?: return null }
        return ScreeningAnswers.fromFlags(flags)
    }

    suspend fun saveIfNoTermo(): Boolean {
        val answers = answers() ?: return false
        val state = repo.snapshot()
        val birth = state.birthDateIso ?: return false
        val assessment =
            ScreeningPolicy.assess(
                birthDate = LocalDate.parse(birth),
                today = state.today,
                answers = answers,
                level = state.level,
                termoAccepted = false,
                termoTypedName = null,
            )
        if (assessment.requiresTermo) return false
        repo.appendScreening(answers, termoAccepted = false, typedName = null)
        return true
    }

    suspend fun acceptTermo(): Boolean {
        val trimmed = name.value.trim()
        if (!checked.value || !ScreeningPolicy.isAcceptableTypedName(trimmed)) {
            nameError.value = !ScreeningPolicy.isAcceptableTypedName(trimmed)
            return false
        }
        val answers = answers() ?: return false
        repo.appendScreening(answers, termoAccepted = true, typedName = trimmed)
        return true
    }

    fun updateName(value: String) {
        name.value = value
        nameError.value = false
    }

    fun updateChecked(value: Boolean) {
        checked.value = value
    }
}
