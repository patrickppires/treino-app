package br.com.malhou.screening

import br.com.malhou.screeningRecord
import kotlin.test.Test
import kotlin.test.assertEquals

class ScreeningLogTest {
    @Test
    fun appendKeepsOlderRecords() {
        val log = ScreeningLog()
        assertEquals(AppendOutcome.STORED, log.append(screeningRecord("a", createdAtEpochMs = 1)))
        assertEquals(AppendOutcome.STORED, log.append(screeningRecord("b", createdAtEpochMs = 2)))
        assertEquals(listOf("a", "b"), log.entries.map { it.id })
        assertEquals("b", log.latest()?.id)
    }

    @Test
    fun duplicateIdIsRejected() {
        val log = ScreeningLog()
        log.append(screeningRecord("a"))
        assertEquals(AppendOutcome.DUPLICATE_ID, log.append(screeningRecord("a", createdAtEpochMs = 9)))
        assertEquals(1, log.entries.size)
    }

    @Test
    fun birthDateCannotChange() {
        val log = ScreeningLog()
        log.append(screeningRecord("a", birthDateIso = "1990-01-01"))
        val changed = screeningRecord("b", birthDateIso = "1991-01-01")
        assertEquals(AppendOutcome.BIRTH_DATE_CHANGED, log.append(changed))
        assertEquals(1, log.entries.size)
    }
}
