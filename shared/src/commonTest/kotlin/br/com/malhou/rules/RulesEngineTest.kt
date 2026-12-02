package br.com.malhou.rules

import br.com.malhou.domain.ConservativeFlag
import br.com.malhou.domain.ExerciseSubstitute
import br.com.malhou.domain.Goal
import br.com.malhou.domain.RtReviewStatus
import br.com.malhou.domain.SubstituteTier
import br.com.malhou.domain.TrainingLevel
import br.com.malhou.domain.TrainingProfile
import br.com.malhou.exercise
import br.com.malhou.testContent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RulesEngineTest {
    private val kneeSlot =
        SessionSlot(
            id = "joelho_ext",
            titlePt = "Extensão de joelho",
            patternIds = listOf("EXT_JOELHO"),
            preferCompound = false,
        )

    @Test
    fun rejectedExerciseIsSkipped() {
        val engine =
            RulesEngine(
                testContent(
                    listOf(
                        exercise("ruim", "EXT_JOELHO", listOf("M1"), status = RtReviewStatus.REJECTED),
                        exercise("bom", "EXT_JOELHO", listOf("M1")),
                    ),
                ),
            )
        val pick = engine.pickForSlot(kneeSlot, request(setOf("M1")), emptySet())
        assertEquals("bom", pick?.exercise?.id)
        assertNull(pick?.substitutedFromId)
    }

    @Test
    fun substituteFillsMissingMachine() {
        val engine =
            RulesEngine(
                testContent(
                    exercises =
                        listOf(
                            exercise("ext", "EXT_JOELHO", listOf("M1")),
                            exercise("press", "JOELHO_EMPURRAR", listOf("M2")),
                        ),
                    substitutes =
                        listOf(
                            ExerciseSubstitute("ext", "press", 0.85, "mesmo grupo", SubstituteTier.A, false),
                        ),
                ),
            )
        val pick = engine.pickForSlot(kneeSlot, request(setOf("M2")), emptySet())
        assertEquals("press", pick?.exercise?.id)
        assertEquals("ext", pick?.substitutedFromId)
        assertEquals(SubstituteTier.A, pick?.substituteTier)
    }

    @Test
    fun directExerciseBeatsSubstitute() {
        val engine =
            RulesEngine(
                testContent(
                    exercises =
                        listOf(
                            exercise("ext", "EXT_JOELHO", listOf("M1")),
                            exercise("press", "JOELHO_EMPURRAR", listOf("M2")),
                        ),
                    substitutes =
                        listOf(
                            ExerciseSubstitute("ext", "press", 0.9, "troca", SubstituteTier.A, false),
                        ),
                ),
            )
        val pick = engine.pickForSlot(kneeSlot, request(setOf("M1", "M2")), emptySet())
        assertEquals("ext", pick?.exercise?.id)
        assertNull(pick?.substitutedFromId)
    }

    @Test
    fun conservativeDropsAvoidAndUsesSafeDose() {
        val engine =
            RulesEngine(
                testContent(
                    listOf(
                        exercise(
                            "barra",
                            "EMP_H",
                            listOf("M1"),
                            flag = ConservativeFlag.EVITAR,
                            level = TrainingLevel.AVANCADO,
                        ),
                        exercise("flexao", "EMP_H", flag = ConservativeFlag.CAUTELA),
                    ),
                ),
            )
        val slot = SessionSlot("empurrar_h", "Empurrar", listOf("EMP_H"), preferCompound = true)
        val request = SuggestionRequest(setOf("M1"), Goal.FORCA, TrainingLevel.AVANCADO, TrainingProfile.CONSERVADOR)
        val workout = engine.suggest(request, listOf(slot))
        assertEquals(listOf("flexao"), workout.exercises.map { it.exerciseId })
        val dose = workout.exercises.single()
        assertEquals(1, dose.setsMin)
        assertEquals(2, dose.setsMax)
        assertEquals(2, dose.recommendedSets)
        assertEquals(10, dose.repsMin)
        assertEquals(15, dose.repsMax)
        assertTrue(dose.rirMin >= 3)
        assertEquals(90, dose.restSecondsMin)
        assertEquals(120, dose.restSecondsMax)
    }

    @Test
    fun normalStrengthDoseDiffersFromConservative() {
        val conservative = RulesEngine.doseFor(Goal.FORCA, TrainingLevel.AVANCADO, TrainingProfile.CONSERVADOR)
        val strength = RulesEngine.doseFor(Goal.FORCA, TrainingLevel.AVANCADO, TrainingProfile.NORMAL)
        assertTrue(strength.repsMax < conservative.repsMin)
        assertTrue(strength.restSecondsMin >= 120)
        assertEquals(
            RulesEngine.doseFor(Goal.HIPERTROFIA, TrainingLevel.INICIANTE, TrainingProfile.CONSERVADOR).setsMax,
            conservative.setsMax,
        )
    }

    @Test
    fun beginnerDoesNotReceiveAdvancedExercise() {
        val engine =
            RulesEngine(
                testContent(
                    listOf(
                        exercise("barra", "EMP_H", listOf("M1"), level = TrainingLevel.AVANCADO),
                        exercise("maquina", "EMP_H", listOf("M1"), level = TrainingLevel.INICIANTE),
                    ),
                ),
            )
        val slot = SessionSlot("empurrar_h", "Empurrar", listOf("EMP_H"), preferCompound = true)
        val pick =
            engine.pickForSlot(
                slot,
                SuggestionRequest(setOf("M1"), Goal.FORCA, TrainingLevel.INICIANTE, TrainingProfile.NORMAL),
                emptySet(),
            )
        assertEquals("maquina", pick?.exercise?.id)
    }

    @Test
    fun andEquipmentIsRequired() {
        val press = exercise("halter", "EMP_H", listOf("M1", "M2"))
        assertTrue(!Availability.canPerform(press, setOf("M1"), emptyList()))
        assertTrue(Availability.canPerform(press, setOf("M1", "M2"), emptyList()))
    }

    @Test
    fun sameInputsProduceTheSameWorkout() {
        val engine = RulesEngine(testContent(listOf(exercise("flexao", "EMP_H"))))
        val request = SuggestionRequest(emptySet(), Goal.SAUDE, TrainingLevel.INICIANTE, TrainingProfile.CONSERVADOR)
        assertEquals(engine.suggest(request), engine.suggest(request))
    }

    @Test
    fun optionalSlotStaysOutOfUncovered() {
        val engine = RulesEngine(testContent(listOf(exercise("flexao", "EMP_H"))))
        val optional = SessionSlot("loco", "Locomoção", listOf("LOCOMOCAO"), preferCompound = false, required = false)
        val workout =
            engine.suggest(
                SuggestionRequest(emptySet(), Goal.SAUDE, TrainingLevel.INICIANTE, TrainingProfile.CONSERVADOR),
                listOf(optional),
            )
        assertTrue(workout.exercises.isEmpty())
        assertTrue(workout.uncoveredSlotIds.isEmpty())
    }

    private fun request(owned: Set<String>) =
        SuggestionRequest(
            ownedMachineIds = owned,
            goal = Goal.HIPERTROFIA,
            level = TrainingLevel.INICIANTE,
            profile = TrainingProfile.CONSERVADOR,
        )
}
