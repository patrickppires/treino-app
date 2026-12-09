package br.com.malhou.routine

import br.com.malhou.domain.TrainingLevel

/** Who the template is aimed at. Changes the emphasis of the split, not the safety rules. */
enum class TemplateAudience {
    MALE,
    FEMALE,
}

data class TemplateItem(
    val exerciseId: String,
    val sets: Int,
    val reps: Int,
    val restSeconds: Int,
    // Junta com o próximo item em bi-set.
    val linkWithNext: Boolean = false,
)

data class TemplateRoutine(
    val name: String,
    val items: List<TemplateItem>,
)

data class WorkoutTemplate(
    val audience: TemplateAudience,
    val level: TrainingLevel,
    val daysPerWeek: Int,
    val title: String,
    val summary: String,
    val routines: List<TemplateRoutine>,
)

/**
 * Ready-made routines: 3 levels × 2 to 6 days a week × 2 audiences.
 * Beginners get guided machines and fewer exercises; advanced get free weights,
 * more volume and bi-sets for arms.
 */
object RoutineTemplates {
    val DAYS = 2..6

    fun all(): List<WorkoutTemplate> =
        TemplateAudience.entries.flatMap { audience ->
            TrainingLevel.entries.flatMap { level -> DAYS.map { days -> build(audience, level, days) } }
        }

    fun find(
        audience: TemplateAudience,
        level: TrainingLevel,
        daysPerWeek: Int,
    ): WorkoutTemplate = build(audience, level, daysPerWeek.coerceIn(DAYS))

    /** Every exercise id the templates use (checked against the catalog in tests). */
    fun exerciseIds(): Set<String> = SLOTS.values.flatMap { it.flatten() }.toSet()

    // ---------- Movimentos e opções por nível (iniciante, intermediário, avançado) ----------

    private enum class Slot(val compound: Boolean) {
        CHEST(true),
        CHEST_INCLINE(true),
        CHEST_FLY(false),
        PULLDOWN(true),
        ROW(true),
        REAR_DELT(false),
        SHOULDER_PRESS(true),
        LATERAL(false),
        BICEPS(false),
        BICEPS_2(false),
        TRICEPS(false),
        TRICEPS_2(false),
        SQUAT(true),
        LEG_PRESS(true),
        LUNGE(true),
        LEG_EXT(false),
        HAMSTRING(false),
        HINGE(true),
        HIP_THRUST(true),
        GLUTE_KICK(false),
        ABDUCTOR(false),
        ADDUCTOR(false),
        CALF(false),
        CORE(false),
        CORE_2(false),
    }

    private val SLOTS: Map<Slot, List<List<String>>> =
        mapOf(
            Slot.CHEST to
                listOf(
                    listOf("supino_maquina_sentado"),
                    listOf("supino_reto_halteres", "supino_maquina_sentado"),
                    listOf("supino_reto_barra", "supino_reto_halteres"),
                ),
            Slot.CHEST_INCLINE to
                listOf(
                    listOf("supino_maquina_sentado"),
                    listOf("supino_inclinado_maquina", "supino_inclinado_halteres"),
                    listOf("supino_inclinado_halteres", "supino_inclinado_barra"),
                ),
            Slot.CHEST_FLY to
                listOf(
                    listOf("peck_deck"),
                    listOf("peck_deck", "crossover_polia_alta"),
                    listOf("crossover_polia_alta", "crucifixo_halteres_reto"),
                ),
            Slot.PULLDOWN to
                listOf(
                    listOf("puxada_alta_frente", "puxada_alta_pegada_neutra"),
                    listOf("puxada_alta_frente", "puxada_alta_supinada"),
                    listOf("barra_fixa", "puxada_alta_pegada_neutra"),
                ),
            Slot.ROW to
                listOf(
                    listOf("remada_sentada_maquina", "remada_baixa_polia"),
                    listOf("remada_baixa_polia", "remada_unilateral_halter_apoio_banco"),
                    listOf("remada_curvada_barra", "remada_cavalinho"),
                ),
            Slot.REAR_DELT to
                listOf(
                    listOf("crucifixo_inverso_maquina"),
                    listOf("face_pull_polia", "crucifixo_inverso_maquina"),
                    listOf("face_pull_polia", "crucifixo_inverso_halteres"),
                ),
            Slot.SHOULDER_PRESS to
                listOf(
                    listOf("desenvolvimento_maquina"),
                    listOf("desenvolvimento_halteres_sentado", "desenvolvimento_maquina"),
                    listOf("desenvolvimento_barra_em_pe", "desenvolvimento_halteres_sentado"),
                ),
            Slot.LATERAL to
                listOf(
                    listOf("elevacao_lateral_maquina", "elevacao_lateral_halteres"),
                    listOf("elevacao_lateral_halteres", "elevacao_lateral_polia"),
                    listOf("elevacao_lateral_halteres", "elevacao_lateral_polia"),
                ),
            Slot.BICEPS to
                listOf(
                    listOf("rosca_biceps_maquina", "rosca_polia_baixa"),
                    listOf("rosca_direta_barra", "rosca_alternada_halteres"),
                    listOf("rosca_direta_barra", "rosca_scott_barra_w"),
                ),
            Slot.BICEPS_2 to
                listOf(
                    listOf("rosca_martelo_halteres"),
                    listOf("rosca_martelo_halteres", "rosca_scott_halter_unilateral"),
                    listOf("rosca_inclinada_halteres", "rosca_martelo_halteres"),
                ),
            Slot.TRICEPS to
                listOf(
                    listOf("triceps_pulley_corda", "triceps_maquina"),
                    listOf("triceps_pulley_barra", "triceps_pulley_corda"),
                    listOf("triceps_testa_halteres", "triceps_pulley_barra"),
                ),
            Slot.TRICEPS_2 to
                listOf(
                    listOf("triceps_maquina"),
                    listOf("triceps_acima_cabeca_polia", "triceps_frances_halter"),
                    listOf("triceps_frances_halter", "triceps_acima_cabeca_polia"),
                ),
            Slot.SQUAT to
                listOf(
                    listOf("agachamento_goblet_halter"),
                    listOf("hack_squat", "agachamento_smith"),
                    listOf("agachamento_livre_barra_rack", "hack_squat"),
                ),
            Slot.LEG_PRESS to
                listOf(
                    listOf("leg_press_sentado", "leg_press_45"),
                    listOf("leg_press_45", "leg_press_sentado_unilateral"),
                    listOf("leg_press_45", "leg_press_vertical"),
                ),
            Slot.LUNGE to
                listOf(
                    listOf("step_up_halteres_banco", "afundo_halteres"),
                    listOf("afundo_halteres", "step_up_halteres_banco"),
                    listOf("agachamento_bulgaro_halteres", "afundo_halteres"),
                ),
            Slot.LEG_EXT to
                listOf(
                    listOf("extensora"),
                    listOf("extensora", "extensora_unilateral"),
                    listOf("extensora_unilateral", "extensora"),
                ),
            Slot.HAMSTRING to
                listOf(
                    listOf("flexora_sentada", "flexora_deitada"),
                    listOf("flexora_deitada", "flexora_sentada"),
                    listOf("flexora_deitada", "flexora_em_pe_unilateral"),
                ),
            Slot.HINGE to
                listOf(
                    listOf("ponte_gluteo_solo"),
                    listOf("stiff_halteres", "hiperextensao_45_gluteo_posterior"),
                    listOf("stiff_barra", "levantamento_terra_barra"),
                ),
            Slot.HIP_THRUST to
                listOf(
                    listOf("hip_thrust_maquina", "hip_thrust_halter_banco"),
                    listOf("hip_thrust_barra_banco", "hip_thrust_maquina"),
                    listOf("hip_thrust_barra_banco", "hip_thrust_maquina"),
                ),
            Slot.GLUTE_KICK to
                listOf(
                    listOf("coice_gluteo_maquina"),
                    listOf("coice_gluteo_polia", "coice_gluteo_maquina"),
                    listOf("coice_gluteo_polia", "pull_through_polia"),
                ),
            Slot.ABDUCTOR to
                listOf(
                    listOf("abdutora_sentada"),
                    listOf("abdutora_sentada", "abducao_quadril_polia"),
                    listOf("abducao_quadril_polia", "abdutora_sentada"),
                ),
            Slot.ADDUCTOR to
                listOf(
                    listOf("adutora_sentada"),
                    listOf("adutora_sentada"),
                    listOf("aducao_quadril_polia", "adutora_sentada"),
                ),
            Slot.CALF to
                listOf(
                    listOf("panturrilha_sentada", "panturrilha_em_pe_maquina"),
                    listOf("panturrilha_em_pe_maquina", "panturrilha_sentada"),
                    listOf("panturrilha_em_pe_maquina", "panturrilha_sentada"),
                ),
            Slot.CORE to
                listOf(
                    listOf("prancha_solo", "abdominal_crunch_solo"),
                    listOf("abdominal_polia_ajoelhado", "prancha_lateral_solo"),
                    listOf("abdominal_polia_ajoelhado", "pallof_press_polia"),
                ),
            Slot.CORE_2 to
                listOf(
                    listOf("bird_dog_solo"),
                    listOf("prancha_solo", "pallof_press_polia"),
                    listOf("abdominal_infra_solo", "prancha_lateral_solo"),
                ),
        )

    // ---------- Dias (fichas) ----------

    private class Day(val name: String, val slots: List<Slot>, val variant: Int = 0)

    private fun day(
        name: String,
        vararg slots: Slot,
        variant: Int = 0,
    ) = Day(name, slots.toList(), variant)

    private fun split(
        audience: TemplateAudience,
        level: TrainingLevel,
        days: Int,
    ): List<Day> {
        val beginner = level == TrainingLevel.INICIANTE
        val female = audience == TemplateAudience.FEMALE
        if (beginner && !female && days >= 5) {
            // Iniciante não precisa de um dia inteiro por músculo: alterna superior, inferior e corpo todo.
            val base = split(audience, level, 4)
            val extra =
                listOf(
                    day("Corpo todo", Slot.LEG_PRESS, Slot.CHEST, Slot.PULLDOWN, Slot.LATERAL, Slot.CORE, variant = 1),
                    day("Corpo todo leve", Slot.SQUAT, Slot.ROW, Slot.SHOULDER_PRESS, Slot.HAMSTRING, Slot.CORE_2),
                )
            return base + extra.take(days - 4)
        }
        return when (days) {
            2 ->
                if (female) {
                    listOf(
                        day(
                            "Corpo todo · ênfase inferior",
                            Slot.LEG_PRESS,
                            Slot.HIP_THRUST,
                            Slot.HAMSTRING,
                            Slot.PULLDOWN,
                            Slot.CHEST,
                            Slot.ABDUCTOR,
                            Slot.CORE,
                        ),
                        day(
                            "Corpo todo · ênfase glúteo",
                            Slot.SQUAT,
                            Slot.HINGE,
                            Slot.GLUTE_KICK,
                            Slot.ROW,
                            Slot.SHOULDER_PRESS,
                            Slot.LEG_EXT,
                            Slot.CORE_2,
                            variant = 1,
                        ),
                    )
                } else {
                    listOf(
                        day(
                            "Corpo todo A",
                            Slot.CHEST,
                            Slot.PULLDOWN,
                            Slot.LEG_PRESS,
                            Slot.SHOULDER_PRESS,
                            Slot.HAMSTRING,
                            Slot.BICEPS,
                            Slot.TRICEPS,
                        ),
                        day(
                            "Corpo todo B",
                            Slot.SQUAT,
                            Slot.ROW,
                            Slot.CHEST_INCLINE,
                            Slot.HINGE,
                            Slot.LATERAL,
                            Slot.CALF,
                            Slot.CORE,
                            variant = 1,
                        ),
                    )
                }
            3 ->
                when {
                    female ->
                        listOf(
                            day(
                                "Inferior · quadríceps e glúteo",
                                Slot.SQUAT,
                                Slot.LEG_PRESS,
                                Slot.LEG_EXT,
                                Slot.ABDUCTOR,
                                Slot.CALF,
                                Slot.CORE,
                            ),
                            day(
                                "Superior",
                                Slot.PULLDOWN,
                                Slot.CHEST,
                                Slot.ROW,
                                Slot.SHOULDER_PRESS,
                                Slot.LATERAL,
                                Slot.TRICEPS,
                                Slot.BICEPS,
                            ),
                            day(
                                "Inferior · posterior e glúteo",
                                Slot.HIP_THRUST,
                                Slot.HINGE,
                                Slot.HAMSTRING,
                                Slot.GLUTE_KICK,
                                Slot.ADDUCTOR,
                                Slot.CORE_2,
                                variant = 1,
                            ),
                        )
                    beginner ->
                        listOf(
                            day(
                                "Corpo todo A",
                                Slot.CHEST,
                                Slot.PULLDOWN,
                                Slot.LEG_PRESS,
                                Slot.HAMSTRING,
                                Slot.LATERAL,
                                Slot.CORE,
                            ),
                            day(
                                "Corpo todo B",
                                Slot.SHOULDER_PRESS,
                                Slot.ROW,
                                Slot.SQUAT,
                                Slot.LEG_EXT,
                                Slot.BICEPS,
                                Slot.TRICEPS,
                                variant = 1,
                            ),
                            day(
                                "Corpo todo C",
                                Slot.CHEST_INCLINE,
                                Slot.PULLDOWN,
                                Slot.HIP_THRUST,
                                Slot.CALF,
                                Slot.REAR_DELT,
                                Slot.CORE_2,
                                variant = 1,
                            ),
                        )
                    else ->
                        listOf(
                            day(
                                "Peito, ombro e tríceps",
                                Slot.CHEST,
                                Slot.CHEST_INCLINE,
                                Slot.CHEST_FLY,
                                Slot.SHOULDER_PRESS,
                                Slot.LATERAL,
                                Slot.TRICEPS,
                                Slot.TRICEPS_2,
                            ),
                            day(
                                "Costas e bíceps",
                                Slot.PULLDOWN,
                                Slot.ROW,
                                Slot.PULLDOWN,
                                Slot.REAR_DELT,
                                Slot.BICEPS,
                                Slot.BICEPS_2,
                                Slot.CORE,
                                variant = 1,
                            ),
                            day(
                                "Pernas",
                                Slot.SQUAT,
                                Slot.LEG_PRESS,
                                Slot.LEG_EXT,
                                Slot.HAMSTRING,
                                Slot.HINGE,
                                Slot.CALF,
                            ),
                        )
                }
            4 ->
                if (female) {
                    listOf(
                        day(
                            "Inferior A · quadríceps",
                            Slot.SQUAT,
                            Slot.LEG_PRESS,
                            Slot.LUNGE,
                            Slot.LEG_EXT,
                            Slot.ABDUCTOR,
                            Slot.CALF,
                        ),
                        day("Superior A", Slot.PULLDOWN, Slot.CHEST, Slot.ROW, Slot.LATERAL, Slot.TRICEPS, Slot.CORE),
                        day(
                            "Inferior B · glúteo e posterior",
                            Slot.HIP_THRUST,
                            Slot.HINGE,
                            Slot.HAMSTRING,
                            Slot.GLUTE_KICK,
                            Slot.ADDUCTOR,
                            Slot.CORE_2,
                            variant = 1,
                        ),
                        day(
                            "Superior B",
                            Slot.ROW,
                            Slot.SHOULDER_PRESS,
                            Slot.PULLDOWN,
                            Slot.REAR_DELT,
                            Slot.BICEPS,
                            Slot.TRICEPS,
                            variant = 1,
                        ),
                    )
                } else {
                    listOf(
                        day(
                            "Superior A",
                            Slot.CHEST,
                            Slot.ROW,
                            Slot.SHOULDER_PRESS,
                            Slot.PULLDOWN,
                            Slot.BICEPS,
                            Slot.TRICEPS,
                        ),
                        day(
                            "Inferior A",
                            Slot.SQUAT,
                            Slot.LEG_PRESS,
                            Slot.LEG_EXT,
                            Slot.HAMSTRING,
                            Slot.CALF,
                            Slot.CORE,
                        ),
                        day(
                            "Superior B",
                            Slot.CHEST_INCLINE,
                            Slot.PULLDOWN,
                            Slot.CHEST_FLY,
                            Slot.ROW,
                            Slot.LATERAL,
                            Slot.BICEPS_2,
                            Slot.TRICEPS_2,
                            variant = 1,
                        ),
                        day(
                            "Inferior B",
                            Slot.HINGE,
                            Slot.LEG_PRESS,
                            Slot.LUNGE,
                            Slot.HAMSTRING,
                            Slot.CALF,
                            Slot.CORE_2,
                            variant = 1,
                        ),
                    )
                }
            5 ->
                if (female) {
                    listOf(
                        day("Inferior · quadríceps", Slot.SQUAT, Slot.LEG_PRESS, Slot.LUNGE, Slot.LEG_EXT, Slot.CALF),
                        day(
                            "Costas e ombros",
                            Slot.PULLDOWN,
                            Slot.ROW,
                            Slot.SHOULDER_PRESS,
                            Slot.LATERAL,
                            Slot.REAR_DELT,
                            Slot.CORE,
                        ),
                        day("Glúteo", Slot.HIP_THRUST, Slot.GLUTE_KICK, Slot.ABDUCTOR, Slot.HINGE, Slot.CORE_2),
                        day(
                            "Peito e braços",
                            Slot.CHEST,
                            Slot.CHEST_FLY,
                            Slot.TRICEPS,
                            Slot.BICEPS,
                            Slot.TRICEPS_2,
                            Slot.BICEPS_2,
                        ),
                        day(
                            "Inferior · posterior",
                            Slot.HINGE,
                            Slot.HAMSTRING,
                            Slot.LEG_PRESS,
                            Slot.ADDUCTOR,
                            Slot.CALF,
                            Slot.CORE,
                            variant = 1,
                        ),
                    )
                } else {
                    listOf(
                        day(
                            "Peito",
                            Slot.CHEST,
                            Slot.CHEST_INCLINE,
                            Slot.CHEST_FLY,
                            Slot.CHEST,
                            Slot.CORE,
                            variant = 0,
                        ),
                        day("Costas", Slot.PULLDOWN, Slot.ROW, Slot.PULLDOWN, Slot.ROW, Slot.REAR_DELT, variant = 0),
                        day("Pernas", Slot.SQUAT, Slot.LEG_PRESS, Slot.LEG_EXT, Slot.HAMSTRING, Slot.HINGE, Slot.CALF),
                        day(
                            "Ombros e abdômen",
                            Slot.SHOULDER_PRESS,
                            Slot.LATERAL,
                            Slot.REAR_DELT,
                            Slot.LATERAL,
                            Slot.CORE,
                            Slot.CORE_2,
                        ),
                        day("Braços", Slot.BICEPS, Slot.TRICEPS, Slot.BICEPS_2, Slot.TRICEPS_2, Slot.CALF),
                    )
                }
            else ->
                if (female) {
                    listOf(
                        day("Glúteo A", Slot.HIP_THRUST, Slot.LUNGE, Slot.GLUTE_KICK, Slot.ABDUCTOR, Slot.CORE),
                        day("Superior A", Slot.PULLDOWN, Slot.CHEST, Slot.ROW, Slot.LATERAL, Slot.TRICEPS),
                        day("Quadríceps", Slot.SQUAT, Slot.LEG_PRESS, Slot.LEG_EXT, Slot.ADDUCTOR, Slot.CALF),
                        day(
                            "Superior B",
                            Slot.ROW,
                            Slot.SHOULDER_PRESS,
                            Slot.PULLDOWN,
                            Slot.REAR_DELT,
                            Slot.BICEPS,
                            variant = 1,
                        ),
                        day(
                            "Posterior e glúteo",
                            Slot.HINGE,
                            Slot.HAMSTRING,
                            Slot.HIP_THRUST,
                            Slot.GLUTE_KICK,
                            Slot.CORE_2,
                            variant = 1,
                        ),
                        day(
                            "Corpo todo leve",
                            Slot.LEG_PRESS,
                            Slot.PULLDOWN,
                            Slot.CHEST,
                            Slot.ABDUCTOR,
                            Slot.CORE,
                            variant = 1,
                        ),
                    )
                } else {
                    listOf(
                        day(
                            "Empurrar A · peito, ombro, tríceps",
                            Slot.CHEST,
                            Slot.SHOULDER_PRESS,
                            Slot.CHEST_FLY,
                            Slot.LATERAL,
                            Slot.TRICEPS,
                        ),
                        day(
                            "Puxar A · costas e bíceps",
                            Slot.PULLDOWN,
                            Slot.ROW,
                            Slot.REAR_DELT,
                            Slot.BICEPS,
                            Slot.BICEPS_2,
                        ),
                        day("Pernas A", Slot.SQUAT, Slot.LEG_PRESS, Slot.LEG_EXT, Slot.HAMSTRING, Slot.CALF),
                        day(
                            "Empurrar B",
                            Slot.CHEST_INCLINE,
                            Slot.SHOULDER_PRESS,
                            Slot.CHEST,
                            Slot.LATERAL,
                            Slot.TRICEPS_2,
                            variant = 1,
                        ),
                        day("Puxar B", Slot.ROW, Slot.PULLDOWN, Slot.REAR_DELT, Slot.BICEPS, Slot.CORE, variant = 1),
                        day(
                            "Pernas B",
                            Slot.HINGE,
                            Slot.LUNGE,
                            Slot.LEG_PRESS,
                            Slot.HAMSTRING,
                            Slot.CALF,
                            Slot.CORE_2,
                            variant = 1,
                        ),
                    )
                }
        }
    }

    // ---------- Montagem ----------

    private fun build(
        audience: TemplateAudience,
        level: TrainingLevel,
        days: Int,
    ): WorkoutTemplate {
        val routines =
            split(audience, level, days).map { day ->
                val cap =
                    when (level) {
                        TrainingLevel.INICIANTE -> 5
                        TrainingLevel.INTERMEDIARIO -> 6
                        TrainingLevel.AVANCADO -> 7
                    }
                val used = mutableSetOf<String>()
                val items =
                    day.slots.take(cap).mapIndexedNotNull { index, slot ->
                        val options = SLOTS.getValue(slot)[level.rank]
                        // Repetir o mesmo movimento no dia usa a próxima opção.
                        val id =
                            (0 until options.size)
                                .map { options[(day.variant + index + it) % options.size] }
                                .firstOrNull { it !in used }
                                ?: options.firstOrNull { it !in used }
                                ?: return@mapIndexedNotNull null
                        used += id
                        item(id, slot, level)
                    }
                TemplateRoutine(day.name, linkArms(items, level))
            }
        return WorkoutTemplate(
            audience = audience,
            level = level,
            daysPerWeek = days,
            title = "${levelName(level)} · ${days}x por semana",
            summary = routines.joinToString(" / ") { it.name.substringBefore(" ·") },
            routines = routines,
        )
    }

    private fun item(
        id: String,
        slot: Slot,
        level: TrainingLevel,
    ): TemplateItem =
        when (level) {
            TrainingLevel.INICIANTE -> TemplateItem(id, 3, if (slot.compound) 12 else 15, if (slot.compound) 90 else 60)
            TrainingLevel.INTERMEDIARIO ->
                TemplateItem(
                    id,
                    if (slot.compound) 4 else 3,
                    if (slot.compound) 10 else 12,
                    if (slot.compound) 120 else 75,
                )
            TrainingLevel.AVANCADO -> TemplateItem(id, 4, if (slot.compound) 8 else 12, if (slot.compound) 150 else 90)
        }

    /** Avançado: bíceps e tríceps seguidos viram bi-set. */
    private fun linkArms(
        items: List<TemplateItem>,
        level: TrainingLevel,
    ): List<TemplateItem> {
        if (level != TrainingLevel.AVANCADO) return items
        val arms =
            SLOTS.filterKeys {
                it in setOf(Slot.BICEPS, Slot.BICEPS_2, Slot.TRICEPS, Slot.TRICEPS_2)
            }.values.flatten().flatten().toSet()
        val out = items.toMutableList()
        var i = 0
        while (i < out.size - 1) {
            if (out[i].exerciseId in arms && out[i + 1].exerciseId in arms) {
                out[i] = out[i].copy(linkWithNext = true)
                i += 2
            } else {
                i += 1
            }
        }
        return out
    }

    private fun levelName(level: TrainingLevel) =
        when (level) {
            TrainingLevel.INICIANTE -> "Iniciante"
            TrainingLevel.INTERMEDIARIO -> "Intermediário"
            TrainingLevel.AVANCADO -> "Avançado"
        }
}
