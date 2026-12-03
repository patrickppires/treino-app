package br.com.malhou

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

class CopyGuardTest {
    @Test
    fun userFacingSourcesAvoidForbiddenWords() {
        val roots =
            listOf(
                File("src/commonMain/kotlin"),
                File("src/commonTest/kotlin"),
                File("../androidApp/src/main"),
                File("androidApp/src/main"),
            ).filter { it.exists() }
        assertTrue(roots.isNotEmpty(), "nenhuma pasta de código encontrada em ${File(".").absolutePath}")
        val forbidden =
            listOf(
                Regex("prescri[cç][aã]o", RegexOption.IGNORE_CASE),
                Regex("profissional", RegexOption.IGNORE_CASE),
                Regex("(?<![\\p{L}])personal(?![\\p{L}])", RegexOption.IGNORE_CASE),
            )
        val hits = mutableListOf<String>()
        roots.forEach { root ->
            root.walkTopDown().filter { file ->
                file.isFile && file.extension in setOf("kt", "kts", "xml")
            }.forEach { file ->
                val text = file.readText()
                forbidden.forEach { pattern ->
                    val scanned =
                        if (file.name == "ScreeningPolicy.kt" && pattern.pattern.contains("profissional")) {
                            text.replace("supervisionado por profissionais de saúde", "")
                        } else {
                            text
                        }
                    if (pattern.containsMatchIn(scanned)) {
                        hits += "${file.path} contém ${pattern.pattern}"
                    }
                }
            }
        }
        assertTrue(hits.isEmpty(), hits.joinToString("\n"))
    }
}
