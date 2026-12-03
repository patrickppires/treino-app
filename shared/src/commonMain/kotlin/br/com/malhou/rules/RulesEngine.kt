package br.com.malhou.rules

import br.com.malhou.domain.ConservativeFlag
import br.com.malhou.domain.ContentSet
import br.com.malhou.domain.Exercise
import br.com.malhou.domain.ExerciseRole
import br.com.malhou.domain.Goal
import br.com.malhou.domain.RtReviewStatus
import br.com.malhou.domain.SignatureStatus
import br.com.malhou.domain.SubstituteTier
import br.com.malhou.domain.TrainingLevel
import br.com.malhou.domain.TrainingProfile

data class SuggestionRequest(
    val ownedMachineIds: Set<String>,
    val goal: Goal,
    val level: TrainingLevel,
    val profile: TrainingProfile,
)

data class TrainingDose(
    val setsMin: Int,
    val setsMax: Int,
    val recommendedSets: Int,
    val repsMin: Int,
    val repsMax: Int,
    val rirMin: Int,
    val restSecondsMin: Int,
    val restSecondsMax: Int,
) {
    init {
        require(setsMin in 1..setsMax)
        require(recommendedSets in setsMin..setsMax)
        require(repsMin in 1..repsMax)
        require(rirMin >= 0)
        require(restSecondsMin in 1..restSecondsMax)
    }
}

data class CandidateExercise(
    val slotId: String,
    val exerciseId: String,
    val exerciseName: String,
    val patternId: String,
    val setsMin: Int,
    val setsMax: Int,
    val recommendedSets: Int,
    val repsMin: Int,
    val repsMax: Int,
    val rirMin: Int,
    val restSecondsMin: Int,
    val restSecondsMax: Int,
    val substitutedFromId: String?,
    val substituteTier: String?,
)

data class CandidateWorkout(
    val contentVersion: String,
    val signatureStatus: SignatureStatus,
    val goal: Goal,
    val level: TrainingLevel,
    val profile: TrainingProfile,
    val exercises: List<CandidateExercise>,
    val uncoveredSlotIds: List<String>,
)

data class SlotPick(
    val exercise: Exercise,
    val substitutedFromId: String?,
    val substituteTier: SubstituteTier?,
)

/**
 * Motor determinístico de treino candidato.
 * Um modelo de linguagem futuro só pode escolher dentro desta lista.
 * No perfil conservador o resultado exclui a flag evitar e fica em 1–2 séries,
 * 10–15 repetições, RIR mínimo 3 e descanso de 90–120 s.
 * Substituto só entra quando não há exercício direto disponível para o padrão.
 */
class RulesEngine(private val content: ContentSet) {
    private val exercisesById = content.exercises.associateBy { it.id }
    private val substitutesByOrigin = content.substitutes.groupBy { it.exerciseId }

    fun suggest(
        request: SuggestionRequest,
        slots: List<SessionSlot> = SessionTemplates.forGoal(request.goal),
    ): CandidateWorkout {
        val used = mutableSetOf<String>()
        val chosen = mutableListOf<CandidateExercise>()
        val uncovered = mutableListOf<String>()
        val dose = doseFor(request.goal, request.level, request.profile)
        slots.forEach { slot ->
            val pick = pickForSlot(slot, request, used)
            if (pick == null) {
                if (slot.required) uncovered += slot.id
                return@forEach
            }
            used += pick.exercise.id
            chosen += pick.toCandidate(slot.id, dose)
        }
        return CandidateWorkout(
            contentVersion = content.contentVersion,
            signatureStatus = content.signatureStatus,
            goal = request.goal,
            level = request.level,
            profile = request.profile,
            exercises = chosen,
            uncoveredSlotIds = uncovered,
        )
    }

    fun pickForSlot(
        slot: SessionSlot,
        request: SuggestionRequest,
        usedIds: Set<String>,
    ): SlotPick? {
        val expanded = Availability.expand(request.ownedMachineIds, content.equipmentAliases)
        val direct =
            content.exercises
                .asSequence()
                .filter { it.padraoId in slot.patternIds }
                .filter { eligible(it, request, expanded, usedIds) }
                .sortedWith(directComparator(slot, request))
                .firstOrNull()
        if (direct != null) {
            return SlotPick(exercise = direct, substitutedFromId = null, substituteTier = null)
        }
        val substitutes = mutableListOf<SubstituteCandidate>()
        content.exercises.forEach { origin ->
            if (origin.padraoId !in slot.patternIds) return@forEach
            substitutesByOrigin[origin.id].orEmpty().forEach { link ->
                val substitute = exercisesById[link.substituteId] ?: return@forEach
                if (!eligible(substitute, request, expanded, usedIds)) return@forEach
                substitutes +=
                    SubstituteCandidate(
                        exercise = substitute,
                        originId = origin.id,
                        tier = link.tier,
                        score = link.score,
                    )
            }
        }
        val best = substitutes.minWithOrNull(substituteComparator) ?: return null
        return SlotPick(
            exercise = best.exercise,
            substitutedFromId = best.originId,
            substituteTier = best.tier,
        )
    }

    private fun eligible(
        exercise: Exercise,
        request: SuggestionRequest,
        expandedOwned: Set<String>,
        usedIds: Set<String>,
    ): Boolean {
        if (exercise.id in usedIds) return false
        if (exercise.rtReviewStatus == RtReviewStatus.REJECTED) return false
        if (exercise.nivel.rank > request.level.rank) return false
        if (request.profile == TrainingProfile.CONSERVADOR && exercise.conservadorFlag == ConservativeFlag.EVITAR) {
            return false
        }
        return Availability.canPerform(exercise, expandedOwned)
    }

    private fun directComparator(
        slot: SessionSlot,
        request: SuggestionRequest,
    ): Comparator<Exercise> {
        val compound: (Exercise) -> Int = { compoundMismatch(slot, it) }
        val guided: (Exercise) -> Int = { if (it.guiada) 0 else 1 }
        return if (request.profile == TrainingProfile.CONSERVADOR) {
            compareBy<Exercise> { it.conservadorFlag.rank }
                .thenBy(guided)
                .thenBy { it.nivel.rank }
                .thenBy(compound)
                .thenBy { it.id }
        } else {
            compareBy<Exercise> { request.level.rank - it.nivel.rank }
                .thenBy(compound)
                .thenBy { it.conservadorFlag.rank }
                .thenBy(guided)
                .thenBy { it.id }
        }
    }

    private fun compoundMismatch(
        slot: SessionSlot,
        exercise: Exercise,
    ): Int {
        val isCompound = exercise.papel == ExerciseRole.COMPOSTO
        return if (isCompound == slot.preferCompound) 0 else 1
    }

    private data class SubstituteCandidate(
        val exercise: Exercise,
        val originId: String,
        val tier: SubstituteTier,
        val score: Double,
    )

    private val substituteComparator =
        compareBy<SubstituteCandidate> { it.tier.rank }
            .thenByDescending { it.score }
            .thenBy { it.exercise.id }
            .thenBy { it.originId }

    private fun SlotPick.toCandidate(
        slotId: String,
        dose: TrainingDose,
    ): CandidateExercise =
        CandidateExercise(
            slotId = slotId,
            exerciseId = exercise.id,
            exerciseName = exercise.nomePt,
            patternId = exercise.padraoId,
            setsMin = dose.setsMin,
            setsMax = dose.setsMax,
            recommendedSets = dose.recommendedSets,
            repsMin = dose.repsMin,
            repsMax = dose.repsMax,
            rirMin = dose.rirMin,
            restSecondsMin = dose.restSecondsMin,
            restSecondsMax = dose.restSecondsMax,
            substitutedFromId = substitutedFromId,
            substituteTier = substituteTier?.name,
        )

    companion object {
        fun doseFor(
            goal: Goal,
            level: TrainingLevel,
            profile: TrainingProfile,
        ): TrainingDose {
            if (profile == TrainingProfile.CONSERVADOR) {
                val recommended = if (level == TrainingLevel.INICIANTE) 1 else 2
                return TrainingDose(
                    setsMin = 1,
                    setsMax = 2,
                    recommendedSets = recommended,
                    repsMin = 10,
                    repsMax = 15,
                    rirMin = 3,
                    restSecondsMin = 90,
                    restSecondsMax = 120,
                )
            }
            return when (goal) {
                Goal.HIPERTROFIA -> TrainingDose(3, 4, 3, 8, 12, 1, 60, 120)
                Goal.FORCA -> TrainingDose(3, 5, 4, 3, 6, 2, 120, 180)
                Goal.EMAGRECIMENTO -> TrainingDose(2, 3, 3, 12, 15, 2, 45, 75)
                Goal.SAUDE -> TrainingDose(2, 3, 2, 10, 15, 2, 60, 90)
            }
        }
    }
}
