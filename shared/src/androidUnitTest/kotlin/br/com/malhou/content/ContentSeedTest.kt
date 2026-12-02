package br.com.malhou.content

import br.com.malhou.domain.RtReviewStatus
import br.com.malhou.domain.SignatureStatus
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ContentSeedTest {
    @Test
    fun bundledSeedLoadsAndMatchesTheCatalog() {
        val loaded = ContentLoader.load(readRepo("src/commonMain/resources/content_sets/0.1.0.json"))
        val content = assertIs<ContentLoad.Ok>(loaded).content
        assertEquals(1, content.schemaVersion)
        assertEquals("0.1.0", content.contentVersion)
        assertEquals(SignatureStatus.PLACEHOLDER, content.signatureStatus)
        assertEquals("unsigned-placeholder", content.signature)
        assertNull(content.signedBy)
        assertNull(content.signedAt)
        assertEquals(21, content.patterns.size)
        assertEquals(60, content.machines.size)
        assertEquals(136, content.exercises.size)
        assertEquals(762, content.substitutes.size)
        assertTrue(content.exercises.all { it.rtReviewStatus == RtReviewStatus.PENDING })
        assertTrue(content.equipmentAliases.any { it.id == "CHEST-CROSS-CABLE" && it.aliasOf == "ARM-PULLEY-CABLE" })
        assertTrue(content.notes.isNotBlank())
    }
}

internal fun readRepo(relative: String): String {
    val candidates = listOf(File(relative), File("shared/$relative"))
    val file =
        candidates.firstOrNull { it.exists() }
            ?: error("não achei $relative a partir de ${File(".").absolutePath}")
    return file.readText()
}
