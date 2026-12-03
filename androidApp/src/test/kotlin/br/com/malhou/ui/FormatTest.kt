package br.com.malhou.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class FormatTest {
    @Test
    fun foldsAccents() {
        assertEquals("biceps", "Bíceps".foldPt())
        assertEquals(true, "Puxada alta".foldPt().contains("puxada"))
    }

    @Test
    fun masksAndParsesBirthInput() {
        assertEquals("03/12/1990", maskBirthInput("03121990"))
        assertEquals("1990-12-03", birthInputToIso("03/12/1990"))
        assertEquals(null, birthInputToIso("31/02/1990"))
        assertEquals("03/12/1990", isoToBirthInput("1990-12-03"))
    }

    @Test
    fun parsesLoadWithComma() {
        assertEquals(LoadParse.Ok(null), parseLoad("  "))
        assertEquals(LoadParse.Ok(12.5), parseLoad("12,5"))
        assertEquals(LoadParse.Ok(20.0), parseLoad("20"))
        assertIs<LoadParse.Invalid>(parseLoad("abc"))
    }
}
