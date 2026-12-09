package br.com.malhou.data

import androidx.room.withTransaction
import br.com.malhou.domain.ContentSet
import br.com.malhou.domain.DefaultGym
import br.com.malhou.domain.Goal
import br.com.malhou.domain.MachineChoice
import br.com.malhou.domain.ScreeningAnswers
import br.com.malhou.domain.ScreeningResult
import br.com.malhou.domain.SetKind
import br.com.malhou.domain.TrainingLevel
import br.com.malhou.domain.WorkoutExerciseRef
import br.com.malhou.domain.WorkoutSetLog
import br.com.malhou.domain.WorkoutStatus
import br.com.malhou.routine.PreviousSet
import br.com.malhou.routine.Routine
import br.com.malhou.routine.RoutineExercise
import br.com.malhou.routine.RoutineRotation
import br.com.malhou.routine.WorkoutTemplate
import br.com.malhou.screening.ScreeningPolicy
import br.com.malhou.workout.SetCheck
import br.com.malhou.workout.SetPlanning
import br.com.malhou.workout.SetProblem
import br.com.malhou.workout.WorkoutEvent
import br.com.malhou.workout.WorkoutRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import java.time.ZoneId
import java.util.UUID

data class WorkoutSummary(
    val workoutId: String,
    val routineName: String?,
    val startedAtEpochMs: Long,
    val endedAtEpochMs: Long,
    val setCount: Int,
    val exerciseCount: Int,
    val volumeKg: Double,
) {
    val minutes: Int get() = ((endedAtEpochMs - startedAtEpochMs) / 60_000L).toInt().coerceAtLeast(0)
}

enum class BirthDateSave {
    SAVED,
    UNCHANGED,
    REJECTED_FUTURE,
    REJECTED_DIFFERENT,
}

data class GateState(
    val selectorConfirmed: Boolean,
    val birthDateIso: String?,
    val goal: Goal,
    val level: TrainingLevel,
    val frequencyPerWeek: Int? = null,
    val termsAccepted: Boolean = false,
    val healthConsentAccepted: Boolean = false,
    val displayName: String? = null,
    val firstLogWarningSeen: Boolean = false,
    val aiPrefsSet: Boolean = false,
    val latestScreening: ScreeningResult?,
    val today: LocalDate,
) {
    val ageYears: Int?
        get() = birthDateIso?.let { ScreeningPolicy.ageYears(LocalDate.parse(it), today) }
}

class MalhouRepository(
    private val db: MalhouDatabase,
    val content: ContentSet,
    private val ids: () -> String = { UUID.randomUUID().toString() },
    private val now: () -> Long = System::currentTimeMillis,
) {
    val catalog = Catalog(content)
    private val json = Json { encodeDefaults = true }

    private val profileDao = db.profileDao()
    private val gymDao = db.gymDao()
    private val choiceDao = db.machineChoiceDao()
    private val flagDao = db.flagDao()
    private val screeningDao = db.screeningDao()
    private val workoutDao = db.workoutDao()
    private val exerciseDao = db.workoutExerciseDao()
    private val setDao = db.workoutSetDao()

    suspend fun ensureSeeded(gymName: String) {
        profileDao.insert(ProfileEntity())
        gymDao.insertIfAbsent(GymEntity(DefaultGym.ID, gymName))
    }

    fun observeGymName(): Flow<String?> = gymDao.observe(DefaultGym.ID).map { it?.nome }

    suspend fun renameGym(name: String) {
        val trimmed = name.trim().take(MAX_NAME)
        if (trimmed.isNotEmpty()) gymDao.upsert(GymEntity(DefaultGym.ID, trimmed))
    }

    // ---------- Fichas ----------

    private val routineDao = db.routineDao()

    fun observeRoutines(): Flow<List<RoutineSummary>> = routineDao.observeSummaries()

    /** Ficha de hoje: a que vem depois da última concluída. */
    fun observeTodayRoutine(): Flow<RoutineSummary?> =
        combine(routineDao.observeSummaries(), workoutDao.observeLastFinishedRoutine()) { list, last ->
            // Ficha ainda sem exercícios não entra no rodízio.
            val ready = list.filter { it.exerciseCount > 0 }
            val next = RoutineRotation.next(ready.map { Routine(it.id, it.name, it.position) }, last)
            list.firstOrNull { it.id == next?.id }
        }

    fun observeRoutine(id: String): Flow<Routine?> =
        routineDao.observe(id).map { it?.let { r -> Routine(r.id, r.name, r.position) } }

    fun observeRoutineExercises(id: String): Flow<List<RoutineExercise>> =
        routineDao.observeExercises(id).map { rows -> rows.map { it.toDomain() } }

    suspend fun createRoutine(name: String): String {
        val id = ids()
        db.withTransaction {
            val position = (routineDao.all().maxOfOrNull { it.position } ?: -1) + 1
            routineDao.upsert(RoutineEntity(id, name.trim().take(MAX_NAME), position))
        }
        return id
    }

    suspend fun renameRoutine(
        id: String,
        name: String,
    ) {
        val current = routineDao.get(id) ?: return
        val trimmed = name.trim().take(MAX_NAME)
        if (trimmed.isNotEmpty()) routineDao.upsert(current.copy(name = trimmed))
    }

    suspend fun deleteRoutine(id: String) = routineDao.delete(id)

    /** Cria as fichas de um modelo pronto (trocando as atuais ou somando no fim da lista). */
    suspend fun applyTemplate(
        template: WorkoutTemplate,
        replace: Boolean,
    ) = db.withTransaction {
        if (replace) routineDao.all().forEach { routineDao.delete(it.id) }
        var position = (routineDao.all().maxOfOrNull { it.position } ?: -1) + 1
        template.routines.forEach { routine ->
            val id = ids()
            routineDao.upsert(RoutineEntity(id, routine.name.take(MAX_NAME), position++))
            var group: String? = null
            var order = 0
            routine.items.forEach { item ->
                val exercise = catalog.exercisesById[item.exerciseId] ?: return@forEach
                order += 1
                val own = if (item.linkWithNext) group ?: item.exerciseId else group
                routineDao.upsertExercise(
                    RoutineExerciseEntity(
                        routineId = id,
                        exerciseId = item.exerciseId,
                        exerciseName = exercise.nomePt,
                        orderIndex = order,
                        targetSets = item.sets,
                        targetReps = item.reps,
                        targetLoadKg = null,
                        restSeconds = item.restSeconds,
                        groupId = own,
                    ),
                )
                group = if (item.linkWithNext) own else null
            }
        }
    }

    suspend fun moveRoutine(
        id: String,
        delta: Int,
    ) = db.withTransaction {
        val all = routineDao.all().map { Routine(it.id, it.name, it.position) }
        RoutineRotation.move(all, id, delta).forEach { (rid, pos) -> routineDao.setPosition(rid, pos) }
    }

    suspend fun addRoutineExercises(
        routineId: String,
        exerciseIds: List<String>,
    ) = db.withTransaction {
        val existing = routineDao.exercises(routineId)
        var order = existing.maxOfOrNull { it.orderIndex } ?: 0
        exerciseIds.distinct().forEach { exerciseId ->
            if (existing.any { it.exerciseId == exerciseId }) return@forEach
            val exercise = catalog.exercisesById[exerciseId] ?: return@forEach
            order += 1
            routineDao.upsertExercise(
                RoutineExercise(routineId, exerciseId, exercise.nomePt, order).toEntity(),
            )
        }
    }

    suspend fun updateRoutineExercise(item: RoutineExercise) {
        routineDao.upsertExercise(
            item.copy(
                targetSets = item.targetSets.coerceIn(1, RoutineExercise.MAX_SETS),
                targetReps = item.targetReps.coerceIn(1, RoutineExercise.MAX_REPS),
                restSeconds = SetPlanning.clampRest(item.restSeconds),
            ).toEntity(),
        )
    }

    suspend fun removeRoutineExercise(
        routineId: String,
        exerciseId: String,
    ) = db.withTransaction {
        val all = routineDao.exercises(routineId).map { it.toDomain().asWorkoutRef() }
        SetPlanning.unlink(all, exerciseId).forEach { (id, group) -> setRoutineGroup(routineId, id, group) }
        routineDao.deleteExercise(routineId, exerciseId)
    }

    suspend fun linkRoutineWithNext(
        routineId: String,
        exerciseId: String,
    ) = db.withTransaction {
        val all = routineDao.exercises(routineId).map { it.toDomain().asWorkoutRef() }
        SetPlanning.linkWithNext(all, exerciseId).forEach { (id, group) -> setRoutineGroup(routineId, id, group) }
    }

    suspend fun unlinkRoutine(
        routineId: String,
        exerciseId: String,
    ) = db.withTransaction {
        val all = routineDao.exercises(routineId).map { it.toDomain().asWorkoutRef() }
        SetPlanning.unlink(all, exerciseId).forEach { (id, group) -> setRoutineGroup(routineId, id, group) }
    }

    private suspend fun setRoutineGroup(
        routineId: String,
        exerciseId: String,
        groupId: String?,
    ) {
        val row = routineDao.exercises(routineId).firstOrNull { it.exerciseId == exerciseId } ?: return
        routineDao.upsertExercise(row.copy(groupId = groupId))
    }

    /**
     * Começa o treino da ficha (ou volta ao treino aberto). Os exercícios chegam com as metas,
     * o descanso e os bi-sets da ficha.
     */
    suspend fun startRoutine(routineId: String): String =
        db.withTransaction {
            workoutDao.active()?.let { return@withTransaction it.id }
            val id = ids()
            workoutDao.insert(
                WorkoutEntity(
                    id = id,
                    gymId = DefaultGym.ID,
                    startedAtEpochMs = now(),
                    endedAtEpochMs = null,
                    status = WorkoutStatus.ACTIVE.stored(),
                    routineId = routineId,
                ),
            )
            routineDao.exercises(routineId).forEach { e ->
                exerciseDao.insert(
                    WorkoutExerciseEntity(
                        workoutId = id,
                        exerciseId = e.exerciseId,
                        exerciseName = e.exerciseName,
                        orderIndex = e.orderIndex,
                        restSeconds = e.restSeconds,
                        groupId = e.groupId,
                        targetSets = e.targetSets,
                        targetReps = e.targetReps,
                        targetLoadKg = e.targetLoadKg,
                    ),
                )
            }
            id
        }

    /** Séries de cada exercício na última vez em que foi feito (para pré-preencher). */
    suspend fun lastTime(
        workoutId: String,
        exerciseIds: List<String>,
    ): Map<String, List<PreviousSet>> =
        exerciseIds.associateWith { exerciseId ->
            setDao.lastTime(exerciseId, workoutId)
                .filter { it.setNumber > 0 && it.subIndex == 0 }
                .map { PreviousSet(it.setNumber, it.reps, it.loadKg) }
        }

    suspend fun workoutSummary(workoutId: String): WorkoutSummary? {
        val workout = workoutDao.get(workoutId) ?: return null
        val sets = setDao.all(workoutId).map { it.toDomain() }
        val routine = workout.routineId?.let { routineDao.get(it) }
        val work = sets.filter { it.kind != SetKind.WARMUP }
        return WorkoutSummary(
            workoutId = workoutId,
            routineName = routine?.name,
            startedAtEpochMs = workout.startedAtEpochMs,
            endedAtEpochMs = workout.endedAtEpochMs ?: now(),
            setCount = work.count { it.subIndex == 0 },
            exerciseCount = sets.map { it.exerciseId }.distinct().size,
            volumeKg = work.sumOf { (it.loadKg ?: 0.0) * it.reps },
        )
    }

    fun observeGate(): Flow<GateState> =
        combine(
            profileDao.observe(),
            flagDao.observeAll(),
            screeningDao.observeLatest(),
        ) { profile, flags, screening ->
            toGate(profile, flags, screening)
        }

    suspend fun snapshot(): GateState =
        toGate(
            profile = profileDao.get(),
            flags = flagDao.all(),
            screening = screeningDao.latest(),
        )

    fun observeChoices(): Flow<List<MachineChoice>> =
        choiceDao.observeAll().map { rows ->
            rows.map { MachineChoice(it.machineId, it.hasMachine, it.updatedAtEpochMs) }
        }

    fun observeOwned(): Flow<Set<String>> =
        choiceDao.observeAll().map { rows ->
            rows.filter { it.hasMachine }.map { it.machineId }.toSet()
        }

    suspend fun setChoice(
        machineId: String,
        hasMachine: Boolean,
    ) {
        choiceDao.upsert(MachineChoiceEntity(machineId, hasMachine, now()))
    }

    suspend fun clearChoice(machineId: String) {
        choiceDao.delete(machineId)
    }

    suspend fun markUndecidedAbsent(machineIds: List<String>) {
        val decided = choiceDao.all().map { it.machineId }.toSet()
        val stamp = now()
        machineIds.filter { it !in decided }.forEach { id ->
            choiceDao.upsert(MachineChoiceEntity(id, false, stamp))
        }
    }

    suspend fun confirmSelector() {
        flagDao.upsert(AppFlagEntity(FLAG_SELECTOR, "true"))
    }

    suspend fun saveBirthDate(iso: String): BirthDateSave {
        val date = LocalDate.parse(iso)
        if (!ScreeningPolicy.isUsableBirthDate(date, today())) return BirthDateSave.REJECTED_FUTURE
        val current = profileDao.get()?.birthDateIso
        if (current == null) {
            profileDao.setBirthDateIfAbsent(iso)
            return BirthDateSave.SAVED
        }
        return if (current == iso) BirthDateSave.UNCHANGED else BirthDateSave.REJECTED_DIFFERENT
    }

    suspend fun updateGoalLevel(
        goal: Goal,
        level: TrainingLevel,
    ) {
        profileDao.updateGoalLevel(goal.stored(), level.stored())
    }

    suspend fun acceptTerms() {
        flagDao.upsert(AppFlagEntity(FLAG_TERMS, "${ScreeningPolicy.TERMS_VERSION}|${now()}"))
    }

    suspend fun acceptHealthConsent() {
        flagDao.upsert(AppFlagEntity(FLAG_HEALTH, "${ScreeningPolicy.HEALTH_CONSENT_VERSION}|${now()}"))
    }

    suspend fun rememberDisplayName(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        flagDao.upsert(AppFlagEntity(FLAG_NAME, trimmed))
    }

    suspend fun acknowledgeFirstLogWarning() {
        flagDao.upsert(AppFlagEntity(FLAG_FIRST_LOG, "true"))
    }

    suspend fun saveAiPrefs(
        goal: Goal,
        level: TrainingLevel,
        frequencyPerWeek: Int,
    ) {
        profileDao.updateGoalLevel(goal.stored(), level.stored())
        flagDao.upsert(AppFlagEntity(FLAG_FREQUENCY, frequencyPerWeek.toString()))
        flagDao.upsert(AppFlagEntity(FLAG_AI_PREFS, "true"))
    }

    suspend fun appendScreening(
        answers: ScreeningAnswers,
        termoAccepted: Boolean,
        typedName: String?,
    ): ScreeningResult {
        val profile = profileDao.get() ?: error("perfil ausente")
        val birth = profile.birthDateIso ?: error("data de nascimento ausente")
        val today = today()
        val assessment =
            ScreeningPolicy.assess(
                birthDate = LocalDate.parse(birth),
                today = today,
                answers = answers,
                level = profile.level.toLevel(),
                termoAccepted = termoAccepted,
                termoTypedName = typedName,
            )
        check(!assessment.blockedMinor)
        if (assessment.requiresTermo) {
            check(termoAccepted && ScreeningPolicy.isAcceptableTypedName(typedName.orEmpty()))
        }
        val storedBirth = screeningDao.oldestBirthDate()
        check(storedBirth == null || storedBirth == birth)
        val keepTermo = assessment.requiresTermo && termoAccepted
        val record =
            ScreeningResult(
                id = ids(),
                createdAtEpochMs = now(),
                birthDateIso = birth,
                ageYears = assessment.ageYears,
                answers = answers,
                anyYes = assessment.anyYes,
                requiresTermo = assessment.requiresTermo,
                termoAccepted = keepTermo,
                termoVersion = if (keepTermo) ScreeningPolicy.TERMO_VERSION else null,
                termoText = if (keepTermo) ScreeningPolicy.termoText else null,
                termoTypedName = if (keepTermo) typedName?.trim() else null,
                validUntilIso = assessment.validUntil.toString(),
            )
        screeningDao.insert(record.toEntity())
        if (keepTermo) {
            flagDao.upsert(AppFlagEntity(FLAG_NAME, typedName!!.trim()))
        }
        return record
    }

    suspend fun startOrResumeWorkout(): String {
        workoutDao.active()?.let { return it.id }
        val id = ids()
        workoutDao.insert(
            WorkoutEntity(
                id = id,
                gymId = DefaultGym.ID,
                startedAtEpochMs = now(),
                endedAtEpochMs = null,
                status = WorkoutStatus.ACTIVE.stored(),
            ),
        )
        return id
    }

    suspend fun exerciseCount(workoutId: String): Int = exerciseDao.count(workoutId)

    fun observeExercises(workoutId: String): Flow<List<WorkoutExerciseRef>> =
        exerciseDao.observe(workoutId).map { rows ->
            rows.map { it.toDomain() }
        }

    fun observeSets(workoutId: String): Flow<List<WorkoutSetLog>> =
        setDao.observe(workoutId).map { rows -> rows.map { it.toDomain() } }

    fun observeHistory(): Flow<List<HistoryProjection>> = workoutDao.observeHistory()

    suspend fun addExercises(
        workoutId: String,
        exerciseIds: List<String>,
    ) {
        db.withTransaction {
            val workout = workoutDao.get(workoutId) ?: return@withTransaction
            if (!WorkoutRules.canMutate(workout.status.toStatus())) return@withTransaction
            var order = exerciseDao.maxOrder(workoutId)
            exerciseIds.distinct().forEach { exerciseId ->
                if (exerciseDao.get(workoutId, exerciseId) != null) return@forEach
                val exercise = catalog.exercisesById[exerciseId] ?: return@forEach
                order += 1
                exerciseDao.insert(
                    WorkoutExerciseEntity(
                        workoutId = workoutId,
                        exerciseId = exerciseId,
                        exerciseName = exercise.nomePt,
                        orderIndex = order,
                    ),
                )
            }
        }
    }

    suspend fun removeExercise(
        workoutId: String,
        exerciseId: String,
    ) {
        db.withTransaction {
            val workout = workoutDao.get(workoutId) ?: return@withTransaction
            if (!WorkoutRules.canMutate(workout.status.toStatus())) return@withTransaction
            setDao.deleteForExercise(workoutId, exerciseId)
            exerciseDao.delete(workoutId, exerciseId)
        }
    }

    suspend fun setRest(
        workoutId: String,
        exerciseId: String,
        seconds: Int,
    ) = mutate(workoutId) {
        exerciseDao.setRest(workoutId, exerciseId, SetPlanning.clampRest(seconds))
    }

    /** Junta com o próximo exercício (bi-set; repetindo vira tri-set). */
    suspend fun linkWithNext(
        workoutId: String,
        exerciseId: String,
    ) = mutate(workoutId) {
        val all = exerciseDao.all(workoutId).map { it.toDomain() }
        SetPlanning.linkWithNext(all, exerciseId).forEach { (id, group) -> exerciseDao.setGroup(workoutId, id, group) }
    }

    suspend fun unlink(
        workoutId: String,
        exerciseId: String,
    ) = mutate(workoutId) {
        val all = exerciseDao.all(workoutId).map { it.toDomain() }
        SetPlanning.unlink(all, exerciseId).forEach { (id, group) -> exerciseDao.setGroup(workoutId, id, group) }
    }

    /** Apaga uma série. Apagar a série principal leva junto os drops/rest-pause dela. */
    suspend fun deleteSet(
        workoutId: String,
        setId: String,
    ) = mutate(workoutId) {
        val all = setDao.all(workoutId)
        val target = all.firstOrNull { it.id == setId } ?: return@mutate
        val kind = target.kind.toSetKind()
        val doomed =
            if (kind != SetKind.WARMUP && target.subIndex == 0) {
                all.filter {
                    it.exerciseId == target.exerciseId && it.setNumber == target.setNumber &&
                        it.kind.toSetKind() != SetKind.WARMUP
                }
            } else {
                listOf(target)
            }
        doomed.forEach { setDao.delete(workoutId, it.id) }
    }

    private suspend fun mutate(
        workoutId: String,
        block: suspend () -> Unit,
    ) {
        db.withTransaction {
            val workout = workoutDao.get(workoutId) ?: return@withTransaction
            if (!WorkoutRules.canMutate(workout.status.toStatus())) return@withTransaction
            block()
        }
    }

    suspend fun logSet(
        workoutId: String,
        exerciseId: String,
        reps: Int,
        loadKg: Double?,
        kind: SetKind = SetKind.WORK,
    ): SetCheck {
        return db.withTransaction {
            val workout = workoutDao.get(workoutId) ?: return@withTransaction SetCheck.Invalid(SetProblem.CLOSED)
            if (!WorkoutRules.canMutate(workout.status.toStatus())) {
                return@withTransaction SetCheck.Invalid(SetProblem.CLOSED)
            }
            val check = WorkoutRules.checkSet(reps, loadKg)
            if (check !is SetCheck.Valid) return@withTransaction check
            val ref =
                exerciseDao.get(workoutId, exerciseId)
                    ?: return@withTransaction SetCheck.Invalid(SetProblem.CLOSED)
            val logged = setDao.forExercise(workoutId, exerciseId).map { it.toDomain() }
            val slot =
                SetPlanning.slotFor(logged, kind)
                    ?: return@withTransaction SetCheck.Invalid(SetProblem.NO_PREVIOUS_SET)
            setDao.insert(
                WorkoutSetEntity(
                    id = ids(),
                    workoutId = workoutId,
                    exerciseId = exerciseId,
                    exerciseName = ref.exerciseName,
                    orderIndex = ref.orderIndex,
                    setNumber = slot.setNumber,
                    reps = reps,
                    loadKg = loadKg,
                    loggedAtEpochMs = now(),
                    kind = kind.stored(),
                    subIndex = slot.subIndex,
                ),
            )
            check
        }
    }

    suspend fun finish(workoutId: String) = close(workoutId, WorkoutEvent.FINISH)

    suspend fun stopForSymptoms(workoutId: String) = close(workoutId, WorkoutEvent.STOP_SYMPTOMS)

    private suspend fun close(
        workoutId: String,
        event: WorkoutEvent,
    ) {
        val workout = workoutDao.get(workoutId) ?: return
        val next = WorkoutRules.transition(workout.status.toStatus(), event) ?: return
        workoutDao.close(workoutId, next.stored(), now())
    }

    private fun toGate(
        profile: ProfileEntity?,
        flags: List<AppFlagEntity>,
        screening: ScreeningEntity?,
    ): GateState {
        val stored = profile ?: ProfileEntity()
        val byKey = flags.associate { it.key to it.value }
        val terms = byKey[FLAG_TERMS]
        val health = byKey[FLAG_HEALTH]
        return GateState(
            selectorConfirmed = byKey[FLAG_SELECTOR] == "true",
            birthDateIso = stored.birthDateIso,
            goal = stored.goal.toGoal(),
            level = stored.level.toLevel(),
            frequencyPerWeek = byKey[FLAG_FREQUENCY]?.toIntOrNull(),
            termsAccepted = terms?.substringBefore('|') == ScreeningPolicy.TERMS_VERSION,
            healthConsentAccepted = health?.substringBefore('|') == ScreeningPolicy.HEALTH_CONSENT_VERSION,
            displayName = byKey[FLAG_NAME]?.takeIf { it.isNotBlank() },
            firstLogWarningSeen = byKey[FLAG_FIRST_LOG] == "true",
            aiPrefsSet = byKey[FLAG_AI_PREFS] == "true",
            latestScreening = screening?.toDomain(),
            today = today(),
        )
    }

    private fun today(): LocalDate {
        val date = java.time.LocalDate.now(ZoneId.systemDefault())
        return LocalDate(date.year, date.monthValue, date.dayOfMonth)
    }

    private fun ScreeningEntity.toDomain(): ScreeningResult =
        ScreeningResult(
            id = id,
            createdAtEpochMs = createdAtEpochMs,
            birthDateIso = birthDateIso,
            ageYears = ageYears,
            answers = json.decodeFromString(ScreeningAnswers.serializer(), answersJson),
            anyYes = anyYes,
            requiresTermo = requiresTermo,
            termoAccepted = termoAccepted,
            termoVersion = termoVersion,
            termoText = termoText,
            termoTypedName = termoTypedName,
            validUntilIso = validUntilIso,
        )

    private fun ScreeningResult.toEntity(): ScreeningEntity =
        ScreeningEntity(
            id = id,
            createdAtEpochMs = createdAtEpochMs,
            birthDateIso = birthDateIso,
            ageYears = ageYears,
            answersJson = json.encodeToString(ScreeningAnswers.serializer(), answers),
            anyYes = anyYes,
            requiresTermo = requiresTermo,
            termoAccepted = termoAccepted,
            termoVersion = termoVersion,
            termoText = termoText,
            termoTypedName = termoTypedName,
            validUntilIso = validUntilIso,
        )

    private fun WorkoutSetEntity.toDomain(): WorkoutSetLog =
        WorkoutSetLog(
            id = id,
            workoutId = workoutId,
            exerciseId = exerciseId,
            exerciseName = exerciseName,
            orderIndex = orderIndex,
            setNumber = setNumber,
            reps = reps,
            loadKg = loadKg,
            loggedAtEpochMs = loggedAtEpochMs,
            kind = kind.toSetKind(),
            subIndex = subIndex,
        )

    private fun WorkoutExerciseEntity.toDomain(): WorkoutExerciseRef =
        WorkoutExerciseRef(
            workoutId,
            exerciseId,
            exerciseName,
            orderIndex,
            restSeconds,
            groupId,
            targetSets,
            targetReps,
            targetLoadKg,
        )

    private fun RoutineExerciseEntity.toDomain(): RoutineExercise =
        RoutineExercise(
            routineId,
            exerciseId,
            exerciseName,
            orderIndex,
            targetSets,
            targetReps,
            targetLoadKg,
            restSeconds,
            groupId,
        )

    private fun RoutineExercise.toEntity(): RoutineExerciseEntity =
        RoutineExerciseEntity(
            routineId,
            exerciseId,
            exerciseName,
            orderIndex,
            targetSets,
            targetReps,
            targetLoadKg,
            restSeconds,
            groupId,
        )

    private companion object {
        const val MAX_NAME = 40
        const val FLAG_SELECTOR = "selector_confirmed"
        const val FLAG_TERMS = "terms_accepted"
        const val FLAG_HEALTH = "health_consent"
        const val FLAG_NAME = "display_name"
        const val FLAG_FIRST_LOG = "first_log_warning"
        const val FLAG_AI_PREFS = "ai_prefs_set"
        const val FLAG_FREQUENCY = "frequency_per_week"
    }
}

internal fun Goal.stored(): String =
    when (this) {
        Goal.HIPERTROFIA -> "hipertrofia"
        Goal.FORCA -> "forca"
        Goal.EMAGRECIMENTO -> "emagrecimento"
        Goal.SAUDE -> "saude"
    }

internal fun TrainingLevel.stored(): String =
    when (this) {
        TrainingLevel.INICIANTE -> "iniciante"
        TrainingLevel.INTERMEDIARIO -> "intermediario"
        TrainingLevel.AVANCADO -> "avancado"
    }

internal fun WorkoutStatus.stored(): String =
    when (this) {
        WorkoutStatus.ACTIVE -> "active"
        WorkoutStatus.FINISHED -> "finished"
        WorkoutStatus.STOPPED_SYMPTOMS -> "stopped_symptoms"
    }

internal fun String.toGoal(): Goal =
    when (this) {
        "hipertrofia" -> Goal.HIPERTROFIA
        "forca" -> Goal.FORCA
        "emagrecimento" -> Goal.EMAGRECIMENTO
        else -> Goal.SAUDE
    }

internal fun String.toLevel(): TrainingLevel =
    when (this) {
        "intermediario" -> TrainingLevel.INTERMEDIARIO
        "avancado" -> TrainingLevel.AVANCADO
        else -> TrainingLevel.INICIANTE
    }

internal fun String.toStatus(): WorkoutStatus =
    when (this) {
        "finished" -> WorkoutStatus.FINISHED
        "stopped_symptoms" -> WorkoutStatus.STOPPED_SYMPTOMS
        else -> WorkoutStatus.ACTIVE
    }

internal fun SetKind.stored(): String =
    when (this) {
        SetKind.WARMUP -> "warmup"
        SetKind.WORK -> "work"
        SetKind.FAILURE -> "failure"
        SetKind.DROP -> "drop"
        SetKind.REST_PAUSE -> "rest_pause"
    }

internal fun String.toSetKind(): SetKind =
    when (this) {
        "warmup" -> SetKind.WARMUP
        "failure" -> SetKind.FAILURE
        "drop" -> SetKind.DROP
        "rest_pause" -> SetKind.REST_PAUSE
        else -> SetKind.WORK
    }
