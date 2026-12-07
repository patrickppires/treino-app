package br.com.malhou.inventory

import br.com.malhou.domain.MachineChoice
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class GymInventoryTest {
    private fun contribution(vararg pairs: Pair<String, Boolean>) =
        GymInventoryContribution(gymRef = "gym-1", contentVersion = "0.1.0", machines = pairs.toMap())

    @Test
    fun fromDropsUnknownIds() {
        val c =
            GymInventoryContribution.from(
                gymRef = "gym-1",
                contentVersion = "0.1.0",
                choices = listOf(MachineChoice("A", true, 1), MachineChoice("GONE", false, 2)),
                catalogIds = setOf("A", "B"),
            )
        assertEquals(mapOf("A" to true), c.machines)
    }

    @Test
    fun jsonRoundTrip() {
        val c = contribution("A" to true, "B" to false)
        val text = c.toJson()
        assertEquals(c, GymInventoryContribution.fromJson(text))
        assertTrue(text.contains("\"gym_ref\":\"gym-1\""))
    }

    @Test
    fun consensusNeedsVotesAndAgreement() {
        val result =
            InventoryConsensus.aggregate(
                listOf(
                    contribution("A" to true, "B" to true, "C" to true),
                    contribution("A" to true, "B" to false),
                    contribution("A" to true, "B" to true),
                ),
            )
        // A: 3/3 sim. B: 2/3 sim (abaixo de 75%). C: só 1 voto.
        assertEquals(mapOf("A" to true), result)
    }

    @Test
    fun consensusCanSayAbsent() {
        val result = InventoryConsensus.aggregate(listOf(contribution("A" to false), contribution("A" to false)))
        assertEquals(mapOf("A" to false), result)
    }

    @Test
    fun prefillNeverOverridesUser() {
        val own = listOf(MachineChoice("A", false, 1))
        assertEquals(mapOf("B" to true), InventoryConsensus.prefill(own, mapOf("A" to true, "B" to true)))
    }

    @Test
    fun rejectsWeakAgreement() {
        assertFailsWith<IllegalArgumentException> { InventoryConsensus.aggregate(emptyList(), agreement = 0.5) }
    }
}
