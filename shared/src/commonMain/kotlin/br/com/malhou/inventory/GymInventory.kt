package br.com.malhou.inventory

import br.com.malhou.domain.MachineChoice
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * What one user marked for one gym, in the shape we will exchange with the
 * future backend. Only catalog ids and yes/no: nothing that identifies the user.
 */
@Serializable
data class GymInventoryContribution(
    @SerialName("schema_version") val schemaVersion: Int = SCHEMA_VERSION,
    @SerialName("gym_ref") val gymRef: String,
    @SerialName("content_version") val contentVersion: String,
    @SerialName("machines") val machines: Map<String, Boolean>,
) {
    fun toJson(): String = json.encodeToString(serializer(), this)

    companion object {
        const val SCHEMA_VERSION = 1
        private val json = Json { ignoreUnknownKeys = true }

        fun fromJson(text: String): GymInventoryContribution = json.decodeFromString(serializer(), text)

        /** Drops ids that are not in the current catalog. */
        fun from(
            gymRef: String,
            contentVersion: String,
            choices: List<MachineChoice>,
            catalogIds: Set<String>,
        ): GymInventoryContribution =
            GymInventoryContribution(
                gymRef = gymRef,
                contentVersion = contentVersion,
                machines =
                    choices
                        .filter { it.machineId in catalogIds }
                        .sortedBy { it.machineId }
                        .associate { it.machineId to it.hasMachine },
            )
    }
}

/** Agreement across several contributions for the same gym. */
object InventoryConsensus {
    /**
     * A machine gets a value only with at least [minVotes] votes and at least
     * [agreement] of them on the same side. Otherwise it stays undecided.
     */
    fun aggregate(
        contributions: List<GymInventoryContribution>,
        minVotes: Int = 2,
        agreement: Double = 0.75,
    ): Map<String, Boolean> {
        require(minVotes >= 1) { "minVotes must be at least 1" }
        require(agreement > 0.5 && agreement <= 1.0) { "agreement must be in (0.5, 1]" }
        val votes = mutableMapOf<String, IntArray>()
        contributions.forEach { c ->
            c.machines.forEach { (id, has) ->
                val tally = votes.getOrPut(id) { IntArray(2) }
                tally[if (has) 1 else 0] += 1
            }
        }
        return votes.mapNotNull { (id, tally) ->
            val total = tally[0] + tally[1]
            when {
                total < minVotes -> null
                tally[1] >= total * agreement -> id to true
                tally[0] >= total * agreement -> id to false
                else -> null
            }
        }.toMap()
    }

    /** Suggestions for machines the user has not marked yet; never overrides the user. */
    fun prefill(
        own: List<MachineChoice>,
        consensus: Map<String, Boolean>,
    ): Map<String, Boolean> {
        val decided = own.map { it.machineId }.toSet()
        return consensus.filterKeys { it !in decided }
    }
}
