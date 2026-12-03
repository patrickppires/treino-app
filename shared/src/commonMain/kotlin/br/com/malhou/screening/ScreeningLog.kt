package br.com.malhou.screening

import br.com.malhou.domain.ScreeningResult

enum class AppendOutcome {
    STORED,
    DUPLICATE_ID,
    BIRTH_DATE_CHANGED,
}

/**
 * Histórico append-only. Não há atualização nem exclusão: uma nova resposta
 * entra como outro registro e a data de nascimento do primeiro fica fixa.
 */
class ScreeningLog {
    private val records = mutableListOf<ScreeningResult>()

    val entries: List<ScreeningResult>
        get() = records.toList()

    fun latest(): ScreeningResult? = records.maxByOrNull { it.createdAtEpochMs }

    fun append(record: ScreeningResult): AppendOutcome {
        if (records.any { it.id == record.id }) return AppendOutcome.DUPLICATE_ID
        val birth = records.firstOrNull()?.birthDateIso
        if (birth != null && birth != record.birthDateIso) return AppendOutcome.BIRTH_DATE_CHANGED
        records += record
        return AppendOutcome.STORED
    }
}
