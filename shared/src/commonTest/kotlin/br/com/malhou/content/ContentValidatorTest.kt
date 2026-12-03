package br.com.malhou.content

import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ContentValidatorTest {
    @Test
    fun minimalDocumentLoads() {
        val loaded = ContentLoader.load(minimal())
        assertIs<ContentLoad.Ok>(loaded)
    }

    @Test
    fun malformedJsonFails() {
        val loaded = ContentLoader.load("{")
        assertIs<ContentLoad.Failed>(loaded)
        assertTrue(loaded.errors.first().contains("JSON"))
    }

    @Test
    fun missingVersionFails() {
        val loaded = ContentLoader.load(minimal().replace("\"content_version\": \"0.1.0\",", ""))
        assertIs<ContentLoad.Failed>(loaded)
    }

    @Test
    fun duplicateExerciseFails() {
        val second = defaultExercise.replace("flexao", "flexao")
        val loaded = ContentLoader.load(minimal(exercises = "$defaultExercise,$second"))
        assertIs<ContentLoad.Failed>(loaded)
        assertTrue(loaded.errors.any { it.contains("duplicado") })
    }

    @Test
    fun unknownPatternFails() {
        val loaded = ContentLoader.load(minimal(exercises = defaultExercise.replace("EMP_H", "NOPE")))
        assertIs<ContentLoad.Failed>(loaded)
        assertTrue(loaded.errors.any { it.contains("padrão desconhecido") })
    }

    @Test
    fun unknownEquipmentFails() {
        val loaded =
            ContentLoader.load(
                minimal(
                    exercises =
                        defaultExercise
                            .replace("\"equipamento_ids\": []", "\"equipamento_ids\": [\"NO-SUCH\"]"),
                ),
            )
        assertIs<ContentLoad.Failed>(loaded)
        assertTrue(loaded.errors.any { it.contains("equipamento desconhecido") || it.contains("sem equipamento") })
    }

    @Test
    fun emptyEquipmentRequiresBodyweight() {
        val loaded = ContentLoader.load(minimal(exercises = defaultExercise.replace("peso_corporal", "livre")))
        assertIs<ContentLoad.Failed>(loaded)
        assertTrue(loaded.errors.any { it.contains("peso corporal") })
    }

    @Test
    fun precisaRtRequiresNote() {
        val loaded =
            ContentLoader.load(
                minimal(exercises = defaultExercise.replace("\"precisa_rt\": false", "\"precisa_rt\": true")),
            )
        assertIs<ContentLoad.Failed>(loaded)
        assertTrue(loaded.errors.any { it.contains("observação") })
    }

    @Test
    fun placeholderCannotCarrySigner() {
        val loaded = ContentLoader.load(minimal(signedBy = "\"RT\"", signedAt = "\"2026-12-02\""))
        assertIs<ContentLoad.Failed>(loaded)
        assertTrue(loaded.errors.any { it.contains("placeholder") })
    }

    @Test
    fun signedRequiresIdentity() {
        val loaded =
            ContentLoader.load(
                minimal(signatureStatus = "signed", signature = "\"sig-real\""),
            )
        assertIs<ContentLoad.Failed>(loaded)
        assertTrue(loaded.errors.any { it.contains("signed_by") })
    }

    @Test
    fun selfSubstituteFails() {
        val link =
            """
            {"exercicio_id":"flexao","substituto_id":"flexao",
            "score":0.9,"motivo":"x","tier":"A","mesmo_equipamento":false}
            """.trimIndent().replace("\n", "")
        val loaded = ContentLoader.load(minimal(substitutes = "[$link]"))
        assertIs<ContentLoad.Failed>(loaded)
        assertTrue(loaded.errors.any { it.contains("si mesmo") })
    }

    @Test
    fun tierMustMatchScore() {
        val link =
            """
            {"exercicio_id":"flexao","substituto_id":"flexao_b",
            "score":0.5,"motivo":"x","tier":"A","mesmo_equipamento":false}
            """.trimIndent().replace("\n", "")
        val extra = defaultExercise.replace("\"exercicio_id\": \"flexao\"", "\"exercicio_id\": \"flexao_b\"")
        val loaded = ContentLoader.load(minimal(exercises = "$defaultExercise,$extra", substitutes = "[$link]"))
        assertIs<ContentLoad.Failed>(loaded)
        assertTrue(loaded.errors.any { it.contains("tier") })
    }

    @Test
    fun badEnumFails() {
        val loaded = ContentLoader.load(minimal(exercises = defaultExercise.replace("iniciante", "elite")))
        assertIs<ContentLoad.Failed>(loaded)
        assertTrue(loaded.errors.any { it.contains("nivel") })
    }

    private fun minimal(
        exercises: String = defaultExercise,
        substitutes: String = "[]",
        signatureStatus: String = "placeholder",
        signature: String = "\"unsigned-placeholder\"",
        signedBy: String = "null",
        signedAt: String = "null",
    ): String =
        """
        {
          "schema_version": 1,
          "content_version": "0.1.0",
          "signature": $signature,
          "signature_status": "$signatureStatus",
          "signed_by": $signedBy,
          "signed_at": $signedAt,
          "notes": "documento mínimo de teste",
          "equipment_aliases": [],
          "movement_patterns": [
            {"id":"EMP_H","nome":"Empurrar","descricao":"d","exemplos":[],"articulacoes":[]}
          ],
          "machines": [
            {
              "id":"CHEST-PRESS-SEL",
              "nome":"Supino",
              "categoria":"Peito",
              "familia":"Supino",
              "grupo_seletor":"Peito",
              "prioridade_seletor":"P0",
              "padrao_origem_csv":"Empurrar horizontal",
              "padrao_ids":["EMP_H"]
            }
          ],
          "exercises": [$exercises],
          "substitutes": $substitutes
        }
        """.trimIndent()

    private val defaultExercise =
        """
        {
          "exercicio_id": "flexao",
          "nome_pt": "Flexão",
          "sinonimos": [],
          "familia_id": "flexao_braco",
          "padrao_id": "EMP_H",
          "musculos_primarios": ["peitoral_maior"],
          "musculos_secundarios": ["triceps"],
          "equipamento_ids": [],
          "tipo_resistencia": "peso_corporal",
          "unilateral": false,
          "nivel": "iniciante",
          "conservador_flag": "cautela",
          "motivo_flag": "teste",
          "precisa_rt": false,
          "observacao_rt": null,
          "fonte": ["teste"],
          "inferencia": true,
          "papel": "composto",
          "guiada": false,
          "perfil_torque": "ND",
          "resumo_execucao": "Desça e empurre.",
          "rt_review_status": "pending"
        }
        """.trimIndent()
}
