package br.com.malhou.rules

import br.com.malhou.content.ContentLoad
import br.com.malhou.content.ContentLoader
import br.com.malhou.content.readRepo
import br.com.malhou.domain.ConservativeFlag
import br.com.malhou.domain.ContentSet
import br.com.malhou.domain.Goal
import br.com.malhou.domain.TrainingLevel
import br.com.malhou.domain.TrainingProfile
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RulesReferenceTest {
    private val content: ContentSet =
        (
            ContentLoader.load(readRepo("src/commonMain/resources/content_sets/0.1.0.json")) as ContentLoad.Ok
        ).content
    private val engine = RulesEngine(content)
    private val json = Json { ignoreUnknownKeys = false }

    @Test
    fun referenceCasesPass() {
        val file =
            json.decodeFromString(
                ReferenceFile.serializer(),
                readRepo("src/commonTest/resources/rules/reference_cases.json"),
            )
        assertTrue(file.cases.isNotEmpty())
        file.cases.forEach { case -> runCase(case) }
    }

    @Test
    fun conservativeCatalogNeverSelectsAvoid() {
        val owned = content.machines.map { it.id }.toSet()
        Goal.entries.forEach { goal ->
            TrainingLevel.entries.forEach { level ->
                val workout =
                    engine.suggest(
                        SuggestionRequest(owned, goal, level, TrainingProfile.CONSERVADOR),
                    )
                assertEquals(
                    workout,
                    engine.suggest(SuggestionRequest(owned, goal, level, TrainingProfile.CONSERVADOR)),
                )
                assertEquals(workout.exercises.size, workout.exercises.map { it.exerciseId }.toSet().size)
                workout.exercises.forEach { item ->
                    val exercise = content.exercises.first { it.id == item.exerciseId }
                    assertTrue(
                        exercise.conservadorFlag != ConservativeFlag.EVITAR,
                        "${goal.name} ${level.name} escolheu ${exercise.id}",
                    )
                    assertTrue(exercise.nivel.rank <= level.rank)
                    assertTrue(Availability.canPerform(exercise, owned, content.equipmentAliases))
                    assertEquals(1, item.setsMin)
                    assertEquals(2, item.setsMax)
                    assertEquals(10, item.repsMin)
                    assertEquals(15, item.repsMax)
                    assertTrue(item.rirMin >= 3)
                    assertEquals(90, item.restSecondsMin)
                    assertEquals(120, item.restSecondsMax)
                }
            }
        }
    }

    @Test
    fun beginnerWithEveryMachineStaysAtBeginnerLevel() {
        val owned = content.machines.map { it.id }.toSet()
        val workout =
            engine.suggest(
                SuggestionRequest(owned, Goal.HIPERTROFIA, TrainingLevel.INICIANTE, TrainingProfile.NORMAL),
            )
        assertTrue(workout.exercises.isNotEmpty())
        workout.exercises.forEach { item ->
            val exercise = content.exercises.first { it.id == item.exerciseId }
            assertEquals(TrainingLevel.INICIANTE, exercise.nivel, exercise.id)
        }
        assertTrue(workout.exercises.any { it.exerciseId == "supino_maquina_sentado" })
    }

    @Test
    fun dumbbellBenchPressNeedsBothImplements() {
        val press = content.exercises.first { it.id == "supino_reto_halteres" }
        assertTrue(!Availability.canPerform(press, setOf("SHO-DUMBBELL-FREE"), content.equipmentAliases))
        assertTrue(
            Availability.canPerform(
                press,
                setOf("SHO-DUMBBELL-FREE", "BENCH-ADJ-FREE"),
                content.equipmentAliases,
            ),
        )
        val bodyweight = content.exercises.first { it.id == "flexao_braco_solo" }
        assertTrue(Availability.canPerform(bodyweight, emptySet(), content.equipmentAliases))
    }

    private fun runCase(case: ReferenceCase) {
        val slots =
            case.slots?.map { slot ->
                SessionSlot(
                    id = slot.id,
                    titlePt = slot.titlePt,
                    patternIds = slot.patternIds,
                    preferCompound = slot.preferCompound,
                    required = slot.required,
                )
            }
        val workout =
            if (slots == null) {
                engine.suggest(case.toRequest())
            } else {
                engine.suggest(case.toRequest(), slots)
            }
        val expect = case.expect
        assertEquals(content.contentVersion, workout.contentVersion, case.id)
        expect.exerciseIds?.let { ids ->
            assertEquals(ids, workout.exercises.map { it.exerciseId }, case.id)
        }
        expect.uncoveredSlotIds?.let { ids ->
            assertEquals(ids, workout.uncoveredSlotIds, case.id)
        }
        expect.substitutedFrom?.let { origins ->
            assertEquals(origins, workout.exercises.map { it.substitutedFromId }, case.id)
        }
        expect.tiers?.let { tiers ->
            assertEquals(tiers, workout.exercises.map { it.substituteTier }, case.id)
        }
        expect.mustInclude?.forEach { id ->
            assertTrue(workout.exercises.any { it.exerciseId == id }, "${case.id} inclui $id")
        }
        expect.mustExclude?.forEach { id ->
            assertTrue(workout.exercises.none { it.exerciseId == id }, "${case.id} exclui $id")
        }
        val chosen = workout.exercises.map { item -> content.exercises.first { it.id == item.exerciseId } }
        expect.noFlag?.let { flag ->
            val banned = ConservativeFlag.valueOf(flag.uppercase())
            chosen.forEach { exercise ->
                assertTrue(exercise.conservadorFlag != banned, "${case.id} ${exercise.id}")
            }
        }
        expect.maxLevel?.let { levelName ->
            val max = level(levelName)
            chosen.forEach { exercise ->
                assertTrue(exercise.nivel.rank <= max.rank, "${case.id} ${exercise.id}")
            }
        }
        expect.dose?.let { dose ->
            workout.exercises.forEach { item ->
                assertEquals(dose.setsMin, item.setsMin, case.id)
                assertEquals(dose.setsMax, item.setsMax, case.id)
                assertEquals(dose.repsMin, item.repsMin, case.id)
                assertEquals(dose.repsMax, item.repsMax, case.id)
                assertEquals(dose.rirMin, item.rirMin, case.id)
                assertEquals(dose.restMin, item.restSecondsMin, case.id)
                assertEquals(dose.restMax, item.restSecondsMax, case.id)
            }
        }
        chosen.forEach { exercise ->
            assertTrue(
                Availability.canPerform(exercise, case.ownedMachineIds.toSet(), content.equipmentAliases),
                "${case.id} ${exercise.id} indisponível",
            )
        }
    }
}

@Serializable
private data class ReferenceFile(val cases: List<ReferenceCase>)

@Serializable
private data class ReferenceCase(
    val id: String,
    @SerialName("owned_machine_ids") val ownedMachineIds: List<String>,
    val goal: String,
    val level: String,
    val profile: String,
    val slots: List<ReferenceSlot>? = null,
    val expect: ReferenceExpect,
) {
    fun toRequest(): SuggestionRequest =
        SuggestionRequest(
            ownedMachineIds = ownedMachineIds.toSet(),
            goal =
                when (goal) {
                    "hipertrofia" -> Goal.HIPERTROFIA
                    "forca" -> Goal.FORCA
                    "emagrecimento" -> Goal.EMAGRECIMENTO
                    "saude" -> Goal.SAUDE
                    else -> error(goal)
                },
            level = level(level),
            profile =
                when (profile) {
                    "conservador" -> TrainingProfile.CONSERVADOR
                    "normal" -> TrainingProfile.NORMAL
                    else -> error(profile)
                },
        )
}

@Serializable
private data class ReferenceSlot(
    val id: String,
    @SerialName("title_pt") val titlePt: String,
    @SerialName("pattern_ids") val patternIds: List<String>,
    @SerialName("prefer_compound") val preferCompound: Boolean,
    val required: Boolean = true,
)

@Serializable
private data class ReferenceExpect(
    @SerialName("exercise_ids") val exerciseIds: List<String>? = null,
    @SerialName("uncovered_slot_ids") val uncoveredSlotIds: List<String>? = null,
    @SerialName("substituted_from") val substitutedFrom: List<String?>? = null,
    val tiers: List<String?>? = null,
    @SerialName("must_include") val mustInclude: List<String>? = null,
    @SerialName("must_exclude") val mustExclude: List<String>? = null,
    @SerialName("no_flag") val noFlag: String? = null,
    @SerialName("max_level") val maxLevel: String? = null,
    val dose: ReferenceDose? = null,
)

@Serializable
private data class ReferenceDose(
    @SerialName("sets_min") val setsMin: Int,
    @SerialName("sets_max") val setsMax: Int,
    @SerialName("reps_min") val repsMin: Int,
    @SerialName("reps_max") val repsMax: Int,
    @SerialName("rir_min") val rirMin: Int,
    @SerialName("rest_min") val restMin: Int,
    @SerialName("rest_max") val restMax: Int,
)

private fun level(value: String): TrainingLevel =
    when (value) {
        "iniciante" -> TrainingLevel.INICIANTE
        "intermediario" -> TrainingLevel.INTERMEDIARIO
        "avancado" -> TrainingLevel.AVANCADO
        else -> error(value)
    }
